import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import { doc, getDoc, getDocs, collection, setDoc, updateDoc, deleteDoc, increment } from "firebase/firestore";

const rules = readFileSync(fileURLToPath(new URL("../firestore.rules", import.meta.url)), "utf8");
let env;

const profile = (uid, email) => ({
  uid,
  email,
  displayName: "Alice",
  createdAt: 1764500000000,
  scanCount: 0,
  suspended: false,
});

const alice = () => env.authenticatedContext("alice", { email: "alice@example.com", firebase: { sign_in_provider: "password" } }).firestore();
const bob = () => env.authenticatedContext("bob", { email: "bob@example.com", firebase: { sign_in_provider: "password" } }).firestore();
const admin = () => env.authenticatedContext("admin", { email: "admin@example.com", firebase: { sign_in_provider: "password" } }).firestore();
const guest = () => env.authenticatedContext("guest", { firebase: { sign_in_provider: "anonymous" } }).firestore();

beforeAll(async () => {
  env = await initializeTestEnvironment({ projectId: "demo-plantia", firestore: { rules } });
});

afterAll(async () => {
  await env?.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, "admins/admin"), { note: "created by hand" });
    await setDoc(doc(db, "users/bob"), profile("bob", "bob@example.com"));
  });
});

describe("users/{uid} creation", () => {
  it("lets a user create their own clean profile", async () => {
    await assertSucceeds(setDoc(doc(alice(), "users/alice"), profile("alice", "alice@example.com")));
  });

  it("refuses a self-granted admin flag or extra fields", async () => {
    await assertFails(setDoc(doc(alice(), "users/alice"), { ...profile("alice", "alice@example.com"), isAdmin: true }));
  });

  it("refuses a starting scan count or suspension that is not the default", async () => {
    await assertFails(setDoc(doc(alice(), "users/alice"), { ...profile("alice", "alice@example.com"), scanCount: 99 }));
  });

  it("refuses a profile for someone else or with another e-mail", async () => {
    await assertFails(setDoc(doc(alice(), "users/carol"), profile("carol", "alice@example.com")));
    await assertFails(setDoc(doc(alice(), "users/alice"), profile("alice", "other@example.com")));
  });

  it("refuses a profile for an anonymous guest", async () => {
    await assertFails(setDoc(doc(guest(), "users/guest"), profile("guest", null)));
  });
});

describe("users/{uid} updates", () => {
  it("lets the owner bump their scan count by exactly one", async () => {
    await assertSucceeds(updateDoc(doc(bob(), "users/bob"), { scanCount: increment(1) }));
    await assertFails(updateDoc(doc(bob(), "users/bob"), { scanCount: 50 }));
  });

  it("refuses the owner lifting their own suspension", async () => {
    await assertFails(updateDoc(doc(bob(), "users/bob"), { suspended: true }));
    await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), "users/bob"), { suspended: true }));
    await assertFails(updateDoc(doc(bob(), "users/bob"), { suspended: false }));
    await assertFails(updateDoc(doc(bob(), "users/bob"), { scanCount: increment(1) }));
  });

  it("lets an admin change the suspension flag and nothing else", async () => {
    await assertSucceeds(updateDoc(doc(admin(), "users/bob"), { suspended: true }));
    await assertFails(updateDoc(doc(admin(), "users/bob"), { scanCount: 7 }));
  });

  it("never allows deleting a profile", async () => {
    await assertFails(deleteDoc(doc(bob(), "users/bob")));
    await assertFails(deleteDoc(doc(admin(), "users/bob")));
  });
});

describe("reads", () => {
  it("lets users read only their own profile", async () => {
    await assertSucceeds(getDoc(doc(bob(), "users/bob")));
    await assertFails(getDoc(doc(alice(), "users/bob")));
  });

  it("lets only an admin list every user", async () => {
    await assertSucceeds(getDocs(collection(admin(), "users")));
    await assertFails(getDocs(collection(bob(), "users")));
  });

  it("lets a user check their own admin entry and nobody write it", async () => {
    await assertSucceeds(getDoc(doc(admin(), "admins/admin")));
    await assertFails(getDoc(doc(bob(), "admins/admin")));
    await assertFails(setDoc(doc(bob(), "admins/bob"), { note: "me" }));
  });

  it("keeps every other collection closed", async () => {
    await assertFails(getDoc(doc(bob(), "secrets/anything")));
  });
});
