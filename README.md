# Cathay Mod - NeoForge 1.21

Cathay Mod est un mod de cultivation et de combat pour Minecraft 1.21, inspiré par les thèmes de la mythologie orientale et de la fantaisie martiale. Ce mod introduit un système de mana complet, des paliers de cultivation, des compétences spéciales et des armes légendaires.

## 🌀 Système de Mana et Cultivation

### 📊 Paliers de Mana (Rangs)
Votre puissance est déterminée par votre mana maximum. En augmentant votre capacité, vous franchissez des paliers qui débloquent de nouveaux pouvoirs :
- **Novice** : < 100 Mana Max
- **Troisième étape** : 100+ Mana Max (Débloque Force, Vitesse et Renforcement)
- **Deuxième étape** : 500+ Mana Max (Débloque Blink Strike et l'Épée des fleurs de Pruniers)
- **Première étape** : 1000+ Mana Max (Débloque la Lance de l'Empereur de Jade, l'Épée du Démon Céleste et la Concentration de combat)
- **Ascendant** : 5000+ Mana Max
- **Transcendant** : 10000+ Mana Max
- **Royaume sans restriction** : 20000+ Mana Max
- **Royaume Profond** : 40000+ Mana Max
- **Royaume de la vie et de la mort** : 80000+ Mana Max
- **Domaine Naturel** : 1 000 000+ Mana Max

### 🧘 Méditation et Progression
- **Activation** : Appuyez sur la touche **M** pour entrer en état de méditation.
- **Effets** :
    - Immobilisation du joueur.
    - Régénération du mana accélérée (x2).
    - **Cultivation** : Si votre mana est au maximum pendant la méditation, vous gagnez **+1 de mana maximum permanent** toutes les 10 secondes.
- **Visuel** : Des particules spirituelles bleues entourent le joueur pendant la pratique.

## 📚 Compétences (Skills)
Apprenez des techniques puissantes via les Livres de Compétence. L'utilisation des compétences consomme du mana et nécessite un palier minimum, ainsi qu'éventuellement une race ou classe spécifique.

- **Force** (Troisième étape) : Augmente temporairement vos dégâts (Coût: 20 Mana).
- **Vitesse** (Troisième étape) : Augmente temporairement votre vitesse (Coût: 20 Mana).
- **Renforcement** (Troisième étape) : Augmente temporairement votre armure et votre dureté (Coût: 20 Mana).
- **Concentration de combat** (Première étape + Classe Artiste martial) : Active un mode qui consomme du mana par seconde (2 Mana/s) et procure Force, Vitesse et Renforcement.
- **Épée Volante** (Première étape + Classe Épéiste) : Une fois active, le clic gauche déclenche une attaque magique à distance (25 blocs) avec dégâts de zone (Coût: 1 Mana/s).
- **Téléportation Offensive (Blink Strike)** (Deuxième étape + Race Dragon) : Téléportation derrière une cible avec dégâts massifs (Coût: 20 Mana).
- **Gestion** : Touche **K** pour ouvrir le menu, lier aux touches **V** et **B**.

## ⚔️ Armes Légendaires
Toutes les armes légendaires ont une **durabilité infinie**.

### 🔱 Lance de l'Empereur de Jade
- **Requis** : Première étape (1000+ Mana Max) + Race Dragon ou Classe Épéiste.
- **Pouvoir (Clic Droit)** : Immobilise les entités dans un rayon de **32 blocs** (30s).
- **Cooldown** : 1 minute.

### 🌑 Épée du Démon Céleste
- **Requis** : Première étape (1000+ Mana Max) + Classe Exorciste.
- **Pouvoir (Clic Droit)** : Enchaînement frénétique de **25 attaques** (1/tick) sur la cible.
- **Effet Passif** : Malédiction (Wither II + Faiblesse II).
- **Coût** : 50 Mana par activation (Pas de cooldown).

### 🌸 Épée des fleurs de Pruniers
- **Requis** : Deuxième étape (500+ Mana Max) + Classe Artiste martial.
- **Pouvoir (Clic Droit)** : Zone de dégâts (16 blocs) pendant 10s.
- **Effet** : Les ennemis subissent **5% de leur santé max** chaque seconde.
- **Cooldown** : 2 minutes.

## 💊 Alchimie et Pilules
Développez votre puissance en consommant des pilules sacrées fabriquées à partir des matériaux de Cathay.

- **Pilule de Mana** : Restaure instantanément **50 points de mana**.
- **Pilule de Cultivation** : Augmente de façon permanente votre **mana maximum de +5**.

Ces pilules peuvent être fabriquées via l'établi en utilisant des Lingots et Gemmes de Cathay combinés à des matériaux précieux (Or, Diamants).

## 🛠️ Commandes Administrateur
Pour les opérateurs (niveau 2+), la commande `/mana` permet de gérer la progression :
- `/mana add <joueurs> <quantité>` : Ajoute du mana actuel.
- `/mana addMax <joueurs> <quantité>` : Ajoute du mana max (et actuel).
- `/mana set <joueurs> <quantité>` : Définit le mana actuel.
- `/mana setMax <joueurs> <quantité>` : Définit le mana max.

## 🎮 Raccourcis Clavier
- **K** : Menu des compétences.
- **P** : Menu Profil (Affiche la race, le mana max et les techniques).
- **V / B** : Emplacements de compétences 1 et 2.
- **M** : Méditation.

## 🧬 Système de Races
Le mod propose désormais des races avec des caractéristiques uniques (fonctions à venir) :
- **Humain** : La race de base de tout cultivateur.
- **Dragon** : Une race légendaire aux pouvoirs immenses.

### Commande de Race
Les administrateurs peuvent changer la race d'un joueur :
- `/race set <joueurs> humain`
- `/race set <joueurs> dragon`

## 🎭 Système de Classes
Le mod introduit également un système de classes pour spécialiser votre personnage :
- **Artiste martial**
- **Mage**
- **Épéiste**
- **Exorciste**

### Commande de Classe
Les administrateurs peuvent définir la classe d'un joueur :
- `/class set <artiste martial|mage|épéiste|exorciste|aucun> <joueurs>`

## 🛠️ Installation

1. Assurez-vous d'avoir **NeoForge 1.21** installé.
2. Placez le fichier `.jar` du mod dans votre dossier `mods`.
3. Lancez le jeu et commencez votre aventure vers l'immortalité !

---
*Développé avec passion pour l'univers de Cathay.*
