package com.example.ui.util

data class EncyclopediaPlant(
    val name: String,
    val scientificName: String,
    val category: String,
    val description: String,
    val careLevel: String, // "Facile", "Moyen", "Difficile"
    val waterNeeds: String, // "Faible", "Modéré", "Élevé"
    val lightNeeds: String, // "Lumière vive", "Mi-ombre", "Soleil direct"
    val toxicity: String, // "Non toxique", "Toxique"
    val iconEmoji: String,
    val careInstructions: String,
    val commonProblemsAndDiseases: String
)

data class CareTip(
    val title: String,
    val category: String, // "Arrosage", "Maladies", "Lumière", "Rempotage"
    val summary: String,
    val content: String,
    val iconEmoji: String
)

object BotanicalEncyclopedia {
    val plants = listOf(
        EncyclopediaPlant(
            name = "Monstera Deliciosa (Faux philodendron)",
            scientificName = "Monstera deliciosa",
            category = "Plante d'intérieur feuillue",
            description = "Une plante tropicale emblématique reconnaissable à ses feuilles découpées et perforées spectaculaires. Très robuste sous nos climats.",
            careLevel = "Facile",
            waterNeeds = "Modéré",
            lightNeeds = "Lumière indirecte brillante",
            toxicity = "Toxique pour les animaux domestiques (oxalates de calcium)",
            iconEmoji = "🌿",
            careInstructions = "Arrosez abondamment lorsque le sol sèche sur les premiers centimètres. Vaporisez régulièrement son feuillage pour maintenir une hygrométrie élevée.",
            commonProblemsAndDiseases = "Feuilles qui jaunissent (excès d'eau), extrémités de feuilles brunes (air trop sec)."
        ),
        EncyclopediaPlant(
            name = "Ficus Lyrata (Figuier lyre)",
            scientificName = "Ficus lyrata",
            category = "Plante d'intérieur majestueuse",
            description = "Arbre d'appartement très populaire, caractérisé par de très grandes feuilles rigides en forme de lyre avec des nervures prononcées.",
            careLevel = "Moyen",
            waterNeeds = "Régulier",
            lightNeeds = "Lumière vive sans soleil direct",
            toxicity = "Toxique (contient du latex irritant)",
            iconEmoji = "🍃",
            careInstructions = "Arrosez régulièrement mais laissez sécher un peu en surface. Nettoyez les feuilles avec un chiffon humide pour qu'elles respirent mieux.",
            commonProblemsAndDiseases = "Perte de feuilles (manque de lumière ou courants d'air), taches brunes (excès d'eau)."
        ),
        EncyclopediaPlant(
            name = "Pilea Peperomioides (Plante à monnaie chinoise)",
            scientificName = "Pilea peperomioides",
            category = "Succulente / Plante d'intérieur",
            description = "Petite plante originaire de Chine, célèbre pour ses petites feuilles rondes et plates suspendues à de longs pétioles fins.",
            careLevel = "Facile",
            waterNeeds = "Modéré",
            lightNeeds = "Lumière indirecte modérée à vive",
            toxicity = "Non toxique pour les animaux de compagnie",
            iconEmoji = "🪙",
            careInstructions = "Arroser modérément, dès que le terreau est sec. Pivoter le pot régulièrement pour que la plante garde un port équilibré.",
            commonProblemsAndDiseases = "Feuilles qui s'enroulent (souvent dû à des températures trop extrêmes), tiges trop longues (manque de lumière)."
        ),
        EncyclopediaPlant(
            name = "Sansevieria trifasciata (Langue de belle-mère)",
            scientificName = "Sansevieria trifasciata",
            category = "Plante grasse / Succulente",
            description = "L'une des plantes d'intérieur les plus robustes qui existent. Capable de survivre dans des conditions d'éclairage très sombres et de sécheresse prolongée.",
            careLevel = "Très facile",
            waterNeeds = "Faible",
            lightNeeds = "S'adapte à tout, de l'ombre au plein soleil",
            toxicity = "Légèrement toxique si ingérée",
            iconEmoji = "🐍",
            careInstructions = "Arroser très peu. Ne laisser aucune eau stagner dans la soucoupe sous peine de faire pourrir les racines.",
            commonProblemsAndDiseases = "Pourriture du collet et des racines (excès d'eau)."
        ),
        EncyclopediaPlant(
            name = "Aloe Vera",
            scientificName = "Aloe vera",
            category = "Succulente médicale/cosmétique",
            description = "Plante acaule dotée d'un gel intérieur très prisé pour ses propriétés apaisantes, hydratantes et cicatrisantes sur la peau.",
            careLevel = "Facile",
            waterNeeds = "Très faible",
            lightNeeds = "Plein soleil ou lumière très vive",
            toxicity = "Toxique pour les animaux si ingéré en quantité",
            iconEmoji = "🌵",
            careInstructions = "Arrosage espacé : une fois toutes les deux semaines au printemps/été, voire une fois par mois en hiver. Utiliser un terreau spécial cactus ultra drainant.",
            commonProblemsAndDiseases = "Ramollissement des feuilles (excès d'eau), flétrissement triste (manque d'exposition solaire)."
        ),
        EncyclopediaPlant(
            name = "Basilic Commun (Ocimum basilicum)",
            scientificName = "Ocimum basilicum",
            category = "Plante aromatique",
            description = "Plante condimentaire royale indispensable en cuisine, appréciée pour ses feuilles vertes brillantes très parfumées de type méditerranéen.",
            careLevel = "Moyen",
            waterNeeds = "Élevé",
            lightNeeds = "Plein soleil (minimum 6 heures par jour)",
            toxicity = "Sans aucune toxicité",
            iconEmoji = "🌱",
            careInstructions = "Arrosage quotidien sans détremper les racines. Pincer régulièrement l'extrémité des tiges pour encourager la ramification et éviter la floraison.",
            commonProblemsAndDiseases = "Mildiou ou pourriture grise (excès d'humidité), pucerons noires (attaques de parasites)."
        )
    )

    val careTips = listOf(
        CareTip(
            title = "Comment bien arroser vos plantes ?",
            category = "Arrosage",
            summary = "Découvrez la règle d'or pour un arrosage parfait et éviter la pourriture racinaire.",
            content = "L'erreur la plus fréquente est l'arrosage excessif. Il est préférable d'attendre que la surface du terreau soit bien sèche (généralement sur 2 à 3 centimètres) avant d'apporter de l'eau. Arrosez toujours jusqu'à ce que l'eau s'écoule par les trous de drainage, puis videz la soucoupe après 15 minutes. N'arrosez jamais si la terre est encore humide.",
            iconEmoji = "💧"
        ),
        CareTip(
            title = "Combattre l'humidité, taches & Mildiou",
            category = "Maladies",
            summary = "Gérer les attaques fongiques comme le mildiou ou la rouille sur les feuilles.",
            content = "Les taches jaunes avec un duvet blanc ou gris sous les feuilles indiquent souvent la présence de maladies cryptogamiques (champignons). Isolez la plante immédiatement des autres. Coupez les feuilles fortement touchées, réduisez l'humidité ambiante, évitez de mouiller le feuillage lors de l'arrosage et appliquez un traitement à base de bicarbonate de soude ou de purin de prêle.",
            iconEmoji = "🍄"
        ),
        CareTip(
            title = "Le bon éclairage en appartement",
            category = "Lumière",
            summary = "Savoir décoder l'exposition indirecte brillante, ombre ou soleil direct.",
            content = "Toutes les plantes ont besoin de lumière pour leur photosynthèse, mais l'intensité requise varie. 'Lumière vive indirecte' signifie placer la plante près d'une grande fenêtre orientée sud ou ouest, mais protégée par un voilage. Si les tiges s'étirent trop ('s'étiolent') et perdent leurs couleurs, rapprochez-la de la lumière. Si des taches brunes apparaissent sur les feuilles exposées, elle brûle.",
            iconEmoji = "☀️"
        ),
        CareTip(
            title = "Quand et comment rempoter vos plantes",
            category = "Rempotage",
            summary = "Les signes clés indiquant qu'une plante a grand besoin d'un nouveau conteneur.",
            content = "Le printemps est la meilleure période pour rempoter. Les signes indicateurs : des racines qui s'échappent des trous sous le pot, ou une croissance complètement stoppée. Choisissez un pot légèrement supérieur au précédent (2 à 3 cm de diamètre en plus) avec des trous de drainage au fond. Disposez des billes d'argile au fond et utilisez un terreau adapté.",
            iconEmoji = "🪴"
        )
    )
}
