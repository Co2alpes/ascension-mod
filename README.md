# Cathay Mod - NeoForge 1.21

Cathay Mod est un mod de cultivation et de combat pour Minecraft 1.21, inspiré par les thèmes de la mythologie orientale et de la fantaisie martiale. Ce mod introduit un système de mana complet, des paliers de cultivation, des compétences spéciales et des armes légendaires.

## 🌀 Système de Mana et Cultivation

### 📊 Paliers de Mana (Rangs)
Votre puissance est déterminée par votre mana maximum. En augmentant votre capacité, vous franchissez des paliers (Rangs) qui débloquent de nouveaux pouvoirs et l'accès à certaines compétences :
- **Novice** : < 100 Mana Max
- **Troisième étape** : 100+ Mana Max (Débloque Force, Vitesse et Renforcement)
- **Deuxième étape** : 500+ Mana Max (Débloque Blink Strike et l'Épée des fleurs de Pruniers)
- **Première étape** : 1000+ Mana Max (Débloque la Lance de l'Empereur de Jade, l'Épée du Démon Céleste, l'Épée Volante et la Concentration de combat)
- **Ascendant** : 5000+ Mana Max
- **Transcendant** : 10000+ Mana Max
- **Royaume sans restriction** : 20000+ Mana Max
- **Royaume Profond** : 40000+ Mana Max
- **Royaume de la vie et de la mort** : 80000+ Mana Max
- **Domaine Naturel** : 1 000 000+ Mana Max (Immortalité approchante)

### 🧘 Méditation et Progression
- **Activation** : Appuyez sur la touche **M** pour entrer en état de méditation.
- **Effets** :
    - Immobilisation du joueur.
    - Régénération du mana accélérée (x2).
    - **Cultivation** : Si votre mana est au maximum pendant la méditation, vous gagnez **+1 de mana maximum permanent** toutes les 10 secondes.
- **Visuel** : Des particules spirituelles bleues entourent le joueur pendant la pratique.

## 📚 Compétences (Skills)
Apprenez des techniques puissantes via les Livres de Compétence. L'utilisation des compétences consomme du mana et nécessite un palier minimum, ainsi qu'éventuellement une race ou classe spécifique.

### 🌟 Compétences Générales
Accessibles à tous les cultivateurs ayant atteint le rang requis.
- **Troisième étape** :
    - **Force** : Augmente temporairement vos dégâts (Coût: 20 Mana).
    - **Vitesse** : Augmente temporairement votre vitesse (Coût: 20 Mana).
    - **Renforcement** : Augmente temporairement votre armure et votre dureté (Coût: 20 Mana).

### 🥋 Artiste Martial
- **Deuxième étape** :
    - **Coup multiple d'épée** : Effectue 6 attaques rapides en cône devant le joueur (Nécessite une épée) (Coût: 20 Mana).
    - **Coup multiple de poings** : Effectue 6 attaques rapides en cône (Nécessite les mains vides, augmente les dégâts des poings) (Coût: 20 Mana).
- **Première étape** :
    - **Concentration de combat** : Active un mode qui consomme du mana par seconde (2 Mana/s) et procure Force, Vitesse et Renforcement.
- **Ascendant** :
    - **Tir de Qi** : Projette une sphère de Qi qui vole droit pendant 1 seconde avant de se guider vers la cible la plus proche (Coût: 20 Mana).
    - **Renforcement des poings** : Infuse les poings d'énergie spirituelle (15s), augmentant les dégâts à mains nues et ajoutant des particules bleues sur les deux mains (Coût: 20 Mana).
    - **Renforcement de l'épée** : Infuse l'épée d'énergie spirituelle (15s), augmentant les dégâts d'épée et ajoutant des particules bleues (suit l'épée même si elle est lâchée) (Coût: 20 Mana).

### ⚔️ Épéiste
- **Première étape** :
    - **Épée Volante** : Une fois active, le clic gauche déclenche une attaque magique à distance (25 blocs) avec dégâts de zone (Coût: 1 Mana/s).

### 🐉 Race Dragon
- **Deuxième étape** :
    - **Téléportation Offensive (Blink Strike)** : Téléportation derrière une cible avec dégâts massifs (Coût: 20 Mana).

### 🔮 Mage de Métal
- **Deuxième étape** :
    - **Peau de Plomb (Buff)** : Le joueur devient massif et résistant. Réduit la vitesse (-50%) mais augmente massivement l'armure (+10), la robustesse (+5) et l'immunité au recul. (Coût : 30 Mana).
    - **Éclat Perforant (Projectile)** : **Canalisation**. Tire des pointes de métal en continu qui ignorent l'armure tant que la touche est maintenue. (Coût : 1 Mana/pic, ~10 pics/s).
    - **Rouille (Debuff)** : Applique Faiblesse et Fatigue de minage aux ennemis dans un rayon de 16 blocs. Des particules de rouille apparaissent sur les cibles. (Coût : 40 Mana).
    - **Transmutation (Utilitaire)** : Transforme les blocs par le regard : Pierre -> Fer -> Or -> Diamant (Gère aussi la Deepslate). (Coût : 10 Mana).
- **Ultime** :
    - **Ultime Transmutation** : Transforme les ennemis en or dans un rayon de 16 blocs. Les immobilise et inflige 8 dégâts par seconde pendant 15 secondes. (Coût : 100 Mana).

### 🔥 Mage de Feu
- **Troisième étape** :
    - **Boule de Feu (Projectile)** : Lance un projectile explosif qui enflamme les ennemis (5s) et inflige des dégâts de zone sans détruire les blocs. (Coût : 30 Mana).
- **Deuxième étape** :
    - **Manteau de Flammes (Buff)** : Immunise contre le feu et brûle les ennemis qui frappent le joueur. (Coût : 40 Mana).
- **Première étape** :
    - **Souffle du Dragon (AOE)** : Crée une zone de feu dévastatrice autour du joueur pendant 10 secondes. (Coût : 60 Mana).
    - **Marche des Cendres (Utilitaire)** : Transforme temporairement la lave sous les pieds en obsidienne ou en magma. (Effet passif/buff).

### ⚡ Mage des Tempêtes (Domaine des Tempêtes)
- **Frappe d'Éclair (Canalisation)** : Maintenir la compétence active canalise un éclair continu sur la cible verrouillée. L'éclair suit la cible pendant 5 secondes maximum. Inflige 2.5 HP/s. (Coût : 30 Mana + 10s de cooldown).
- **Tempête (Zone)** : Invoque une tempête persistante de 15 blocs de rayon pendant 10 secondes. Les ennemis subissent Ralentissement II et 2 HP/s. Des éclairs frappent continuellement depuis les nuages. (Coût : 40 Mana + 20s de cooldown).
- **Tornade (Zone)** : Crée une tornade de 4 blocs de rayon et 15 blocs de hauteur pendant 7 secondes. Aspire, soulève et fait tourner les ennemis dans les airs tout en infligeant 3 HP/s. Avec éclairs électriques occasionnels. (Coût : 35 Mana + 15s de cooldown).
- **Chaîne d'Éclairs (Projectile)** : Lance un éclair qui saute automatiquement jusqu'à 5 cibles (portée de saut : 8 blocs). Les dégâts diminuent de 20% à chaque saut (4 HP de base, minimum 30%). N'affecte jamais le lanceur. (Coût : 25 Mana + 10s de cooldown).
- **Serre de la Nuit (ULTIME)** : Invoque une zone maudite massive de 20 blocs de rayon pendant 10 secondes. Des mains spectrales sortent du sol pour agripper les victimes. Applique Wither IV, Ralentissement III, Faiblesse III, Ténèbres et inflige 6 HP/s. Effet visuel de doigts sombres et d'âmes tourmentées. (Coût : 80 Mana + 60s de cooldown).

### 🔮 Domaine Mystique
- **Clone (Invocation)** : Crée un clone du lanceur pendant 30 secondes. Le clone attaque automatiquement les ennemis proches (portée : 16 blocs) et possède 50% des statistiques du lanceur (santé, dégâts, armure). Il copie visuellement le joueur avec transparence et particules magiques. (Coût : 50 Mana + 60s de cooldown).
- **Éclairs de Balthakk (Projectile)** : Lance un éclair mystique doré qui traverse les ennemis et ignore l'armure. Inflige 8 HP de dégâts avec effet visuel d'énergie mystique dorée. (Coût : 35 Mana + 8s de cooldown).
- **Bandes Cramoises de Cyttorak (Contrôle)** : Projette des bandes mystiques rouges qui immobilisent la cible pendant 5 secondes. La cible subit Lenteur IV et ne peut ni bouger ni attaquer. Effet visuel de bandes rouges enroulées. (Coût : 40 Mana + 15s de cooldown).
- **Dimension Miroir (Zone Ascendant)** : Crée une sphère dorée de 30 blocs de rayon pendant 30 secondes. À l'intérieur, le temps semble suspendu avec particules mystiques intenses. Les ennemis subissent Lenteur III et Faiblesse II. Visuellement spectaculaire avec sphère lumineuse et particules dorées continues. (Coût : 100 Mana + 10 minutes de cooldown à la désactivation).
- **Projection Astrale (ULTIME)** : Le corps physique reste sur place tandis que l'esprit explore en mode spectateur. L'esprit est invincible mais ne peut interagir avec le monde. Plus on s'éloigne du corps, plus la consommation de mana augmente. Le corps physique reste visible et vulnérable. (Coût : Variable selon distance).

## 🎭 Artefacts Mystiques

Le mod introduit deux artefacts légendaires inspirés de la sorcellerie mystique, chacun avec des pouvoirs uniques liés au temps et à l'espace.

### 🧣 Cape de Lévitation (Cloak of Levitation)
Artefact équipé dans le slot de plastron. Activer/désactiver avec **Shift + Clic Droit**.
- **Pouvoir 1 : Vol** : Permet un vol libre et fluide semblable au mode créatif. Consomme 2 Mana/s pendant le vol.
- **Capacité** : Durabilité équivalente à un plastron de diamant.

### 👁️ Œil d'Agamotto (Eye of Agamotto)
Artefact équipé dans le slot de casque. Activer/désactiver avec **Shift + Clic Droit**. Chaque pouvoir se sélectionne avec la touche **K**.
- **Pouvoir 1 : Zone de Restauration Temporelle** : Crée une zone de 10 blocs de rayon pendant 30 secondes. À l'intérieur, les alliés reçoivent Régénération III et les ennemis subissent 3 HP/s avec des particules vertes de restauration temporelle. (Coût : 80 Mana + 60s de cooldown).
- **Pouvoir 2 : Retour Temporel Personnel** : Sauvegarde automatiquement votre position, santé et nourriture toutes les 5 secondes. À l'activation, vous êtes instantanément restauré à l'état d'il y a 5 secondes (position, santé, nourriture). Effet visuel de remontée du temps avec particules dorées. (Coût : 50 Mana + 30s de cooldown).
- **Pouvoir 3 : Manipulation Temporelle** :
  - Maintenez **Ctrl** pour charger l'accélération du temps (3 stades : Faible/Moyen/Fort selon durée de maintien).
  - Maintenez **Shift** pour charger le rajeunissement (3 stades également).
  - Relâcher la touche verrouille le stade et le mode choisi.
  - Appuyez sur **K** pour activer l'effet dans un rayon de 10 blocs.
  - **Accélération** : Vieillit les entités (bébés → adultes), fait pousser les cultures, transforme les blocs (Pierre → Deepslate → Charbon → Fer → Or → Diamant, Herbe → Arbre mort, etc.).
  - **Rajeunissement** : Inverse le processus (adultes → bébés, régression des cultures et des blocs).
  - L'intensité dépend du stade (1 = 1 étape, 2 = 2 étapes, 3 = 3 étapes de transformation).
  - (Coût : 40 Mana).
- **Capacité** : Durabilité équivalente à un casque de diamant.

### ⚙️ Gestion
- **Touche K** : Ouvrir le menu des compétences.
- **Touches V et B** : Utiliser les compétences liées.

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

## 💊 Alchimie et Four Alchimique
Développez votre puissance en fabriquant des pilules sacrées.

### 🏺 Le Four Alchimique
Le **Four Alchimique** est le bloc central pour tout alchimiste. 
- **Interface** : Possède 3 slots d'ingrédients, 1 slot de carburant et 1 slot de sortie.
- **Fonctionnement** : 
    - Placez les 3 ingrédients requis (l'ordre n'importe pas).
    - Ajoutez du carburant en bas à gauche.
    - Une flèche de progression blanche indique l'avancement.
    - **Indicateur de réussite** : Les slots d'ingrédients deviennent **verts** quand la recette est valide.

### 📖 Livre de Recettes d'Alchimie
Utilisez le **Livre de Recettes d'Alchimie** pour consulter la liste des crafts disponibles. Il affiche les ingrédients nécessaires et le résultat pour chaque pilule.

### 💊 Les Pilules
- **Pilule de Mana** : Restaure instantanément **50 points de mana**.
    - *Ingrédients* : Lingot de Cathay + Or + Bouteille en verre.
- **Pilule de Cultivation** : Augmente de façon permanente votre **mana maximum de +5**.
    - *Ingrédients* : Lingot de Cathay + Gemme de Cathay + Diamant.

## 🛠️ Commandes Administrateur
Pour les opérateurs (niveau 2+), les commandes suivantes permettent de gérer la progression :

### 💧 Gestion du Mana
- `/mana add <targets> <quantité>` : Ajoute du mana actuel.
- `/mana addMax <targets> <quantité>` : Ajoute du mana max (et actuel).
- `/mana set <targets> <quantité>` : Définit le mana actuel.
- `/mana setMax <targets> <quantité>` : Définit le mana max.

### 🧬 Gestion de la Race
- `/race set <targets> <humain|dragon>` : Change la race du joueur.

### 🎭 Gestion de la Classe
- `/class set <artiste_martial|mage|epeiste|exorciste|aucun> <targets>` : Définit la classe du joueur.

## 🎮 Raccourcis Clavier
- **K** : Menu des compétences.
- **P** : Menu Profil (Affiche la race, la classe, le mana max, le rang et les techniques apprises. Donne accès aux **Arbres de Compétences**).
- **V / B** : Emplacements de compétences 1 et 2.
- **M** : Méditation.

## 🧬 Système de Races et Classes

Le mod propose un système de progression croisé entre votre Race et votre Classe, chacune possédant son propre **Arbre de Compétences**.

### 🧬 Races Disponibles
- **Humain** : Accès à l'arbre de vitalité et régénération.
- **Dragon** : Accès à l'arbre de robustesse et écailles draconiques.

### 🎭 Classes Disponibles
- **Artiste martial** : Spécialiste du combat au corps à corps.
- **Mage** : Maître des énergies spirituelles.
- **Épéiste** : Expert dans le maniement des lames et des épées volantes.
- **Exorciste** : Chasseur de démons utilisant des pouvoirs occultes.

---

## 🌳 Arbres de Compétences (Skill Trees)

Chaque joueur possède deux arbres de compétences distincts accessibles via le **Menu Profil (Touche P)**.

### 📈 Progression
- Cliquez sur les boutons **"Arbre de [Race]"** ou **"Arbre de [Classe]"** dans votre profil.
- Débloquez des nœuds de compétences en dépensant de l'**Expérience (niveaux)**.
- Chaque compétence nécessite également un **prérequis de Mana** (votre mana actuel doit être supérieur ou égal à la valeur indiquée).
- Certains nœuds nécessitent d'avoir débloqué des compétences parentes au préalable.
- Les effets sont passifs (ex: régénération, résistance) ou débloquent l'accès à de nouvelles techniques.
- **Note** : Les arbres de compétences sont dynamiques et se mettent à jour automatiquement si vous changez de race ou de classe via les commandes.

### 🛠️ Configuration (Admins & Moddeurs)
Les arbres de compétences sont entièrement configurables via des fichiers JSON situés dans :
`src/main/resources/data/cathaymod/skill_trees/`
- `races/humain.json`
- `races/dragon.json`
- `classes/epeiste.json`
- `classes/artiste_martial.json`
- `classes/mage_metal.json`
- `classes/mage_feu.json`

Vous pouvez modifier les **prérequis de mana (`manaRequirement`)**, les **coûts en exp (`expCost`)**, les positions, les descriptions et les dépendances sans toucher au code. Utilisez la commande `/reload` pour appliquer les changements en jeu.

---

## 🛠️ Installation

1. Assurez-vous d'avoir **NeoForge 1.21** installé.
2. Placez le fichier `.jar` du mod dans votre dossier `mods`.
3. Lancez le jeu et commencez votre aventure vers l'immortalité !

## 🛡️ Crédits
*Développé avec passion pour l'univers de Cathay.*
