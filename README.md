<div align="center">

<img src="docs/images/banner.jpg" alt="Bannière Kauri Liquid Glass" width="100%" />

<br />

<img src="docs/images/icon.jpg" alt="Icône Kauri" width="96" style="border-radius: 22px;" />

# Kauri

**Application Android de finances personnelles — local-first, multidevise et assistée par saisie vocale hybride (IA + hors-ligne)**

![Kotlin](https://img.shields.io/badge/Kotlin-Compose-1E6CE0?style=flat-square&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android-API%2024%2B-0D8A82?style=flat-square&logo=android&logoColor=white)
![Storage](https://img.shields.io/badge/Stockage-Room%20%28100%25%20local%29-4F46E5?style=flat-square)
![AI](https://img.shields.io/badge/IA-Firebase%20AI%20Logic-2B82FF?style=flat-square&logo=firebase&logoColor=white)
![Devise](https://img.shields.io/badge/Devise-FCFA%20%28XOF%29%20%2B%206-0EA5E9?style=flat-square)

</div>

---

## Aperçu

**Kauri** est une application Android moderne construite en **Kotlin & Jetpack Compose** avec une interface lumineuse **Liquid Glass** inspirée du verre dépoli, mêlant bleu ciel, blanc perle et reflets irisés.

Vos données financières restent **100 % stockées sur votre appareil** (base SQLite locale via Room) : aucun compte, aucun serveur privé et aucune synchronisation forcée.

### Galerie d'aperçus

> *Les visuels ci-dessous sont des aperçus illustratifs de l'interface Kauri (écran d'accueil à zéro, dictée vocale hybride, statistiques multidevises et budgets).*

<div align="center">
<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/images/home.jpg" alt="Accueil Kauri" width="280" /><br />
      <sub><b>Accueil Liquid Glass</b> — Solde net, actions rapides, santé financière & portefeuilles</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/images/voice.jpg" alt="Saisie vocale hybride Kauri" width="280" /><br />
      <sub><b>Saisie vocale hybride</b> — Dictée audio Gemini IA & parseur français hors-ligne</sub>
    </td>
  </tr>
</table>
</div>

<br />

<div align="center">
  <img src="docs/images/stats_budgets.jpg" alt="Statistiques et Budgets Kauri" width="90%" /><br />
  <sub><b>Statistiques & Budgets</b> — Score de santé, répartition par catégorie, évolution mensuelle et objectifs d'épargne</sub>
</div>

---

## Fonctionnalités principales

### Design Liquid Glass clair
- Palette harmonisée **bleu ciel, cobalt soyeux, blanc perle, sarcelle marine et lavande irisée**.
- **Mode clair actif par défaut** (avec options Clair / Sombre / Système et « Réduire la transparence » pour un contraste maximal).
- Typographie soignée (**Plus Jakarta Sans**, **Inter** et **JetBrains Mono** embarquées localement) avec chiffres tabulaires alignés (`tnum`).
- Barre de navigation flottante en verre dépoli sur smartphone et **Navigation Rail** adaptatif sur tablette / grand écran.
- **Icône adaptative Android** sur mesure (cauri en verre nacré et irisé sur fond bleu ciel `#4EA4F7`).

### Comptes, opérations & démarrage propre à 0
- **Aucun jeu de données de test** : au premier lancement, tous les soldes, opérations, budgets, objectifs et récurrences démarrent à **0**.
- **5 portefeuilles prêts à l'emploi** (à `0 FCFA`) : *Espèces*, *Wave*, *Orange Money*, *Banque*, *Épargne* (extensible, archivage pris en charge).
- Saisie rapide de **dépenses**, **revenus** et **virements** avec calculatrice intégrée (`2500+1500`, `10000*2-3500`…).
- Pièces jointes photo (reçus) via le **sélecteur photo Android sans permission large** (`PickVisualMedia`).
- Recherche, filtres par mois/type, duplication, édition et suppression.

### Saisie vocale hybride (Gemini IA + hors-ligne)
- **Dictée audio directe** via le bouton micro (enregistrement `.m4a` AAC 16 kHz avec minuteur en direct et retour d'erreur clair si le micro est indisponible ou la dictée trop courte).
- **Transcription + extraction JSON structurée en un seul appel** grâce à **Gemini via Firebase AI Logic** (`gemini-4-hydrogen` avec bascule automatique de secours vers `gemini-3.5-flash-lite`), sécurisé par App Check — **aucune clé API à saisir**.
- **Mode hors-ligne « Local FR »** déterministe :
  - Nombres français écrits en toutes lettres (`quinze mille`, `deux mille cinq cents`).
  - Raccourcis (`5k`, `12,5k`) et séparateurs de milliers espace ou point (`15 000`, `15.000`, `1.250.000`).
  - Dates relatives (`hier`, `avant-hier`, `il y a 3 jours`, jours de la semaine).
  - Phrases multi-opérations (`Taxi 2500 Wave, repas 3500 espèces`).
  - Détection automatique des virements et des deux comptes source/destination (`Virement 50k banque vers épargne`).

### Budgets, objectifs, récurrences & statistiques
- **Budgets mensuels** par catégorie avec barres de progression sémantiques (*Serein*, *Attention ≥ 80 %*, *Dépassé ≥ 100 %*) et reconduction depuis le mois précédent.
- **Objectifs d'épargne** avec dépôts/retraits rapides et calcul de l'effort mensuel recommandé.
- **Opérations récurrentes** (quotidien, hebdomadaire, mensuel, annuel) avec moteur de rattrapage idempotent au lancement.
- **Score de santé financière** (`/100`, en attente tant qu'aucune donnée n'est saisie) basé sur le taux d'épargne, le respect des budgets, le coussin de sécurité et la progression des objectifs.
- **Graphiques natifs Compose** : anneau de score, répartition par catégorie (donut interactif), flux revenus/dépenses sur 6 mois et évolution du solde.

### Notifications locales
- **Canal « Alertes de budget »** (priorité haute) : notification instantanée à **80 %** et **100 %** du plafond, déclenchée aussi lors des duplications, saisies vocales et récurrences.
- **Canal « Rappel quotidien Kauri »** : alarme programmable (`setInexactRepeating`, sans permission d'alarme exacte) automatiquement restaurée au démarrage de l'application.
- **Icône de barre de statut vectorielle monochrome** dédiée (`ic_stat_kauri`).
- Bouton **Tester** dans les Réglages avec gestion explicite des permissions refusées ou des notifications désactivées.

### Confidentialité, multidevise & sauvegardes
- **7 devises** prises en charge : `XOF` (FCFA, défaut), `XAF`, `EUR`, `USD`, `CAD`, `MAD`, `CHF`.
- **Mode discret** pour masquer instantanément les montants à l'écran.
- **Verrouillage biométrique** (empreinte, visage ou code appareil via AndroidX Biometric).
- **Export CSV** (compatible Excel FR), **sauvegarde / restauration complète JSON** et option **« Remettre à 0 »**.

---

## Architecture du projet

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Point d'entrée (App Check + edge-to-edge)
├── data/local/
│   ├── Entities.kt                  # Modèles Room (comptes, catégories, opérations, budgets, objectifs, récurrences)
│   ├── Daos.kt                      # Requêtes SQLite réactives (Flow)
│   ├── KauriDatabase.kt             # Base Room v2 (migration propre vers 0)
│   ├── DefaultSeedData.kt           # 5 portefeuilles à 0 & catégories harmonisées
│   ├── KauriPreferences.kt          # DataStore (devise, thème clair par défaut, rappels, IA, sécurité)
│   └── KauriRepository.kt           # Couche d'accès et rattrapage des récurrences
├── service/
│   ├── AppCheckInit.kt              # Firebase App Check (Debug / reCAPTCHA Enterprise)
│   ├── AudioRecorderHelper.kt       # Enregistrement audio AAC (.m4a)
│   ├── GeminiVoiceAiService.kt      # Firebase AI Logic (gemini-4-hydrogen + secours gemini-3.5-flash-lite)
│   ├── FrenchVoiceParser.kt         # Parseur NLP français 100 % hors-ligne
│   ├── NotificationHelper.kt        # Canaux, alertes budget, rappel quotidien & test
│   ├── FinancialHealthService.kt    # Soldes, projections, tranches, séries 6 mois & score
│   ├── CurrencyFormatter.kt         # Formatage multidevise & mode discret
│   ├── SafeCalculator.kt            # Évaluateur d'expressions arithmétiques
│   ├── BackupExportService.kt       # Export CSV/JSON, import SAF & reçus internes
│   └── BiometricHelper.kt           # Authentification biométrique locale
├── viewmodel/
│   └── KauriViewModel.kt            # StateFlow MVVM & orchestration métier
└── ui/
    ├── KauriApp.kt                  # Navigation Compose, barre flottante & verrouillage biométrique
    ├── theme/                       # Color.kt, Theme.kt, Type.kt (Liquid Glass clair)
    ├── components/                  # GlassComponents, FinanceCharts, TransactionRow, KauriIcons
    └── screens/                     # Home, Transactions, Stats, Budgets, Accounts, Settings, Editor & Voice sheets
```

---

## Stack technique

| Composant | Technologie |
| :--- | :--- |
| Langage & UI | **Kotlin**, **Jetpack Compose**, **Material Design 3** |
| Architecture | **MVVM** (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`) |
| Navigation | **Navigation Compose** adaptative (Barre flottante / Navigation Rail) |
| Persistance | **Room (SQLite)** + **DataStore Preferences** |
| IA vocale & texte | **Firebase AI Logic** (`gemini-4-hydrogen` / `gemini-3.5-flash-lite`) + **App Check** |
| Sécurité | **AndroidX Biometric** |
| Images | **Coil Compose** + **Android Photo Picker** |
| Polices | **Plus Jakarta Sans**, **Inter**, **JetBrains Mono** (locales dans `res/font/`) |
| Tests | **JUnit 4** (`KauriDomainTest`) & **Robolectric** |

---

## Permissions Android (moindre privilège)

- `INTERNET` & `ACCESS_NETWORK_STATE` : requis uniquement pour l'analyse vocale/texte via **Gemini (Firebase AI Logic)**.
- `RECORD_AUDIO` : demandé à l'exécution uniquement lors d'un appui sur le micro.
- `POST_NOTIFICATIONS` : demandé à l'exécution (Android 13+) lors de l'activation du rappel quotidien ou d'un test de notification.
- `VIBRATE` : retour haptique et alertes de notification.
- *Aucune permission de stockage large (`READ_MEDIA_IMAGES` / `READ_EXTERNAL_STORAGE`).*

---

## Compiler & tester

```bash
# Compiler l'application en debug
./gradlew assembleDebug

# Lancer les tests unitaires métier (calculatrice, formatage FCFA, parseur vocal FR, récurrences, score)
./gradlew :app:testDebugUnitTest --tests com.example.KauriDomainTest
```

> **Note sur Firebase AI Logic** : le projet utilise l'attestation Firebase App Check (`app/google-services.json` et `app/src/main/res/values/firebase_applet_config.xml`) et ne nécessite aucune clé `GEMINI_API_KEY` dans `.env`.

---

## Licence & confidentialité

Kauri est conçu selon une approche **100 % local-first** : vos comptes, soldes, budgets, objectifs et justificatifs restent sur votre appareil. Seul l'audio ou le texte explicitement soumis via la fonction **Analyser IA** est transmis à Firebase AI Logic (Gemini) pour transcription et extraction.
