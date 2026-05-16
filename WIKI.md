# 🏯 Wiki Officiel - Cathay Mod (NeoForge 1.21)

Bienvenue dans le wiki de **Cathay Mod**, un mod de cultivation et de combat pour Minecraft 1.21, inspiré par la mythologie orientale et la fantaisie martiale.

---

## 🌀 Système de Mana et Cultivation

Le mana est le cœur de votre puissance. Il régit l'accès aux techniques et définit votre rang dans le monde de la cultivation.

### 📊 Les Rangs de Puissance
Votre rang est déterminé par votre **Mana Maximum**. Chaque palier franchi débloque de nouvelles opportunités.

| Rang | Mana Max Requis | Déblocages Notables |
| :--- | :--- | :--- |
| **Novice** | < 100 | Début de l'aventure |
| **Troisième étape** | 100+ | Force, Vitesse, Renforcement |
| **Deuxième étape** | 500+ | Téléportation Offensive, Épée des fleurs de Pruniers |
| **Première étape** | 1 000+ | Épée Volante, Concentration de combat, Armes Légendaires |
| **Ascendant** | 5 000+ | Compétences avancées (Tir de Qi, etc.) |
| **Transcendant** | 10 000+ | - |
| **Royaume sans restriction** | 20 000+ | - |
| **Royaume Profond** | 40 000+ | - |
| **Royaume de la vie et de la mort** | 80 000+ | - |
| **Domaine Naturel** | 1 000 000+ | Immortalité approchante |

### 🧘 La Méditation
La méditation est la méthode principale pour augmenter votre potentiel.
- **Touche :** `M`
- **Effets :** Immobilisation, régénération de mana doublée.
- **Progression :** Si votre mana est au maximum pendant la méditation, vous gagnez **+1 de mana maximum permanent** toutes les 10 secondes.

---

## 🧬 Races et Classes

Votre identité définit votre style de combat et vos arbres de compétences.

### 🧬 Les Races
- **Humain :** Se concentre sur la vitalité et la régénération.
- **Dragon :** Accès à la robustesse naturelle et aux écailles draconiques.

### 🎭 Les Classes
- **Artiste martial :** Spécialiste du corps à corps et du renforcement physique.
- **Épéiste :** Maître des lames et des techniques d'épées volantes.
- **Mage :** Expert en manipulation d'énergies spirituelles.
- **Exorciste :** Chasseur de démons utilisant des pouvoirs occultes.

---

## 📚 Compétences (Skills)

Les compétences s'apprennent via des **Livres de Compétence**. Elles consomment du mana et peuvent avoir des prérequis de rang, de race ou de classe.

### 🌟 Compétences Générales (Rang 3)
- **Force :** Augmente temporairement les dégâts (20 Mana).
- **Vitesse :** Augmente temporairement la vitesse (20 Mana).
- **Renforcement :** Augmente temporairement l'armure (20 Mana).

### 🥋 Techniques de Combat
| Compétence | Rang | Classe/Race | Description | Coût |
| :--- | :--- | :--- | :--- | :--- |
| **Coup multiple d'épée** | 2ème | Artiste Martial | 6 attaques rapides en cône (épée requise) | 20 Mana |
| **Coup multiple de poings** | 2ème | Artiste Martial | 6 attaques rapides (mains nues) | 20 Mana |
| **Téléportation Offensive** | 2ème | Dragon | Téléportation derrière une cible + dégâts | 20 Mana |
| **Épée Volante** | 1ère | Épéiste | Attaque magique à distance (clic gauche) | 1 Mana/s |
| **Concentration de combat** | 1ère | - | Mode actif : Force, Vitesse, Renforcement | 2 Mana/s |
| **Tir de Qi** | Ascendant | Artiste Martial | Sphère d'énergie guidée | 20 Mana |
| **Renforcement (Épée/Poing)** | Ascendant | Artiste Martial | Infuse l'arme/poing d'énergie (15s) | 20 Mana |

---

### 🔮 Mage de Métal
Le Mage de Métal manipule les minerais et les structures métalliques pour le combat et l'utilité.

| Compétence | Rang | Classe | Description | Coût |
| :--- | :--- | :--- | :--- | :--- |
| **Peau de Plomb** | 2ème | Mage | Buff de résistance massif, réduit la vitesse | 30 Mana |
| **Éclat Perforant** | 2ème | Mage | Canalisation de pics de métal ignorant l'armure | 1 Mana/pic |
| **Rouille** | 2ème | Mage | Debuff de zone (Faiblesse, Fatigue de minage) | 40 Mana |
| **Transmutation** | - | Mage | Transforme Pierre -> Fer -> Or -> Diamant | 10 Mana |
| **Ultime Transmutation**| Ultime | Mage | Immobilise et transmute les ennemis en or | 100 Mana |
### 🔥 Mage de Feu
Le Mage de Feu utilise la puissance des flammes pour carboniser ses ennemis et naviguer dans les environnements volcaniques.

| Compétence | Rang | Classe | Description | Coût |
| :--- | :--- | :--- | :--- | :--- |
| **Boule de Feu** | 3ème | Mage | Lance un projectile explosif qui enflamme | 30 Mana |
| **Manteau de Flammes** | 2ème | Mage | Immunité feu + brûle les attaquants | 40 Mana |
| **Souffle du Dragon** | 1ère | Mage | Zone de feu sphérique (10s) | 60 Mana |
| **Marche des Cendres** | 1ère | Mage | Marche sur la lave (Lave -> Obsidienne) | - |

---

## 🌳 Arbres de Compétences (Skill Trees)

Accessible via le menu **Profil (Touche P)**, chaque Race et Classe possède son propre arbre.
- **Déblocage :** Nécessite de l'expérience (niveaux) et un certain montant de mana actuel.
- **Configuration :** Les administrateurs peuvent modifier les coûts et prérequis dans `src/main/resources/data/cathaymod/skill_trees/`.

---

## ⚔️ Armes Légendaires
Ces armes possèdent une **durabilité infinie**.

| Arme | Prérequis | Pouvoir (Clic Droit) | Coût/Cooldown |
| :--- | :--- | :--- | :--- |
| **Lance de l'Empereur de Jade** | 1ère étape + Dragon/Épéiste | Immobilise les entités (32 blocs) | 1 min CD |
| **Épée du Démon Céleste** | 1ère étape + Exorciste | 25 attaques rapides sur la cible | 50 Mana |
| **Épée des fleurs de Pruniers** | 2ème étape + Artiste Martial | Zone de dégâts (16 blocs, 5% HP/s) | 2 min CD |

---

## 🏺 Alchimie et Ressources

### 🏺 Le Four Alchimique
Le Four Alchimique est utilisé pour raffiner les ressources et créer des pilules. Il nécessite du carburant et 3 ingrédients. Un indicateur vert apparaît quand la recette est correcte.

### 💎 Matériaux
- **Minerai de Cathay :** Se trouve dans les profondeurs.
- **Gemme de Cathay / Lingot de Cathay :** Matériaux de base pour l'équipement et les pilules.

### 💊 Pilules Sacrées
- **Livre de Recettes :** Permet de voir tous les crafts d'alchimie.
- **Pilule de Mana :** Restaure 50 points de mana.
  - *Recette :* Lingot de Cathay + Or + Bouteille de verre.
- **Pilule de Cultivation :** **+5 Mana Max** de façon permanente.
  - *Recette :* Lingot de Cathay + Gemmes de Cathay + Diamants.

---

## 🎮 Raccourcis et Commandes

### Claviers
- `K` : Menu des compétences (pour activer/lier).
- `P` : Menu Profil & Arbres de compétences.
- `V` / `B` : Utiliser les compétences liées.
- `M` : Méditation.

### Commandes Admin
- `/mana <add|addMax|set|setMax> <joueur> <valeur>`
- `/race set <joueur> <humain|dragon>`
- `/class set <artiste_martial|mage|mage_metal|mage_feu|epeiste|exorciste|aucun> <joueur>`

---
*Ce document sert de référence officielle pour la progression dans le Cathay Mod.*
