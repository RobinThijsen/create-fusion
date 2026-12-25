# Create: Fusion

Addon de fusion nucléaire pour [Create](https://modrinth.com/mod/create) : allumer un plasma, le garder allumé, et transformer sa chaleur en rotation.

**Version 1.0.0.** Un tokamak grandeur nature, à construire bloc par bloc en quatre tailles, une vraie salle des turbines à vapeur, et une salle de contrôle pour les piloter à distance. Tout se fabrique en survie, et le combustible comme l'entretien sont automatisables.

En jeu, les tutoriels Ponder (touche W ou Z sur un bloc du mod) présentent chaque composant, puis montrent comment construire le réacteur, l'allumer, produire le combustible et gérer les déchets. JEI est facultatif : il affiche ce que fait chaque machine.

## Prérequis

- Minecraft 1.21.1 avec NeoForge 21.1.219 ou plus récent
- Create 6.0.10 ou plus récent (6.0.x)

## Construire le réacteur

1. Poser le **contrôleur**, à mi-hauteur du futur réacteur.
2. Régler la **taille** sur sa façade (maintenir le clic droit).
3. Clic droit avec la **clé** : le plan montre en fantôme les blocs à poser, une couche à la fois, et encadre en rouge ce qui gêne. Les lunettes d'ingénieur comptent ce qui reste.
4. Placer les **machines** sur la ceinture, à la place de boîtiers en tungstène : au plus un bloc au-dessus ou en dessous du contrôleur, l'arbre tourné vers l'extérieur.
5. Ouvrir des **hublots** : clic droit avec la clé sur un boîtier en tungstène.

| Taille | Dimensions | Blocs | Alimentations | Chauffages, injecteurs et pompes à vide | Blocs de turbine nourris | Puissance |
|---|---|---|---|---|---|---|
| Petit | 19 × 11 | 1401 | 4 | 1 de chaque | 4 | ×1 (4,2 millions de SU) |
| Compact | 23 × 13 | 2151 | 6 | 2 | 8 | ×2 |
| Standard | 29 × 15 | 3525 | 8 | 3 | 16 | ×4 |
| Géant | 35 × 17 | 6183 | 12 | 4 | 32 | ×8 |

Des divertors en alliage demandent aussi au moins un port de divertor. Les ports de couverture sont facultatifs.

| Composant | Rôle |
|---|---|
| Boîtier en tungstène | Parois de l'enceinte à vide. N'importe lequel se raccorde aux pompes et aux tuyaux. Le verre convient aussi, mais sans raccord |
| Couverture au lithium | Tapisse l'intérieur, sauf le fond |
| Divertor, pur ou en alliage | Couvre le fond de la chambre. Les purs ne s'usent jamais |
| Bobines toroïdales | Entourent l'enceinte et tiennent le plasma |
| Bobines poloïdales | Quatre anneaux à plat qui façonnent le plasma |
| Solénoïde | Colonne centrale. Se charge en 20 secondes avant chaque allumage |

En mode créatif, cette commande pose un réacteur complet (`tokamak_small`, `tokamak_compact`, `tokamak_standard` ou `tokamak_giant`) :

```
/place template createfusion:tokamak_small
```

Pour l'essayer : des moteurs créatifs à 256 RPM devant les alimentations, le chauffage et la pompe à vide, à 128 RPM devant l'injecteur, puis du deutérium et du tritium dans l'injecteur. Le plasma s'allume environ une minute après. Il lui faut ensuite de l'eau : voir ci-dessous.

## Produire de la puissance

La chaleur du plasma part avec l'eau des parois. C'est une seule et même eau qui tourne en boucle :

1. **Parois** du réacteur : une pompe collée à n'importe laquelle en extrait l'eau brûlante.
2. **Échangeurs de chaleur** : ils prennent la chaleur de l'eau, qu'une pompe renvoie dans n'importe quelle paroi.
3. **Chaudière** : un réservoir à fluide de Create posé sur les échangeurs. Une turbine posée dessus le change en chaudière, comme un moteur à vapeur : il montre une jauge, et son toit s'ouvre sous la turbine. On y voit monter l'eau, qui bout dès que les échangeurs la chauffent. Toute son eau part en vapeur : une pompe doit en amener en continu.
4. **Turbine** : une hélice que la vapeur fait tourner.

Le niveau de la chaudière est le plus bas des trois que montrent les lunettes, comme avec des moteurs à vapeur, jusqu'à 18 :

| | Pour un niveau | Par échangeur et bloc de turbine (2 niveaux) |
|---|---|---|
| Taille | 4 blocs de réservoir | 8 blocs, soit une colonne de 8 de haut |
| Eau | 10 mB par tick | 20 mB par tick |
| Chaleur | un demi-échangeur | 1 échangeur bien alimenté en eau brûlante |

Comme les réservoirs, les turbines s'assemblent en 2×2 ou en 3×3 pour n'en faire qu'une : une seule hélice aussi large, qui additionne la puissance de ses blocs. Un support fixé sur les bords de la chaudière la porte. Un arbre posé dessus récupère la rotation : au milieu sur une turbine de 3×3, au-dessus de n'importe quel bloc sur une de 2×2, où un pignon le relie à l'hélice. La turbine tourne d'elle-même dans le sens de ce qui entraîne déjà l'arbre.

À puissance nominale, un bloc de turbine utilise 8 mB d'eau brûlante par tick (160 mB/s) et donne 1 million de SU. Il monte à 10 mB par tick, soit 1,3 million de SU.

Les échangeurs chauffent aussi les **moteurs à vapeur** de Create, seuls ou avec une turbine sur la même chaudière : chacun vaut jusqu'à un brûleur surchauffé.

Les parois d'un petit réacteur contiennent 8 000 mB d'eau, et celles d'un géant 64 000. Il suffit de les remplir une fois : ensuite, rien ne se perd. C'est un circuit séparé de l'eau de la chaudière. Des échangeurs côte à côte n'en font qu'un, jusqu'à 64 : un seul tuyau suffit à l'aller et un au retour. Des blocs de turbine en trop se partagent la même vapeur, et celle qui ne sert pas est perdue. Une pompe mécanique débite 1 mB par tick pour 2 RPM : le géant demande donc plusieurs pompes.

Une centrale complète, déjà reliée et prête à démarrer, se pose en mode créatif avec cette commande :

```
/place template createfusion:power_plant
```

**Si l'eau ne revient pas**, ou si l'eau brûlante n'est pas évacuée, les parois brûlent : l'alarme sonne, puis il s'arrête tout seul en une demi-minute à puissance nominale, sans rien casser. Il faut le laisser refroidir, puis autoriser le redémarrage par un clic droit ou un signal de redstone sur le contrôleur. Relancer un petit réacteur demande environ 280 000 SU : mieux vaut garder une source de secours.

## Matériaux

| Produit | Fabrication |
|---|---|
| Boîtier en tungstène | Clic droit avec une plaque de tungstène, pur ou en alliage, sur un bloc de fer industriel (ou déployeur) |
| Fil de cuivre | Tréfileuse : 1 plaque de cuivre → 8 fils |
| Bobinage de cuivre | 9 fils |
| Argile | Mixeur : 1 gravier, 1 sable et 250 mB d'eau → 1 bloc |
| Céramique de lithium | Presse et bassin chauffé : 1 poudre de lithium et 2 boules d'argile → 2 |
| Tungstène pur | Minerai du Nether, de Y 8 à 60 et surtout vers le bas (pioche en netherite). Presse et bassin : 1 brut et 250 mB de lave → 1 lingot |
| Ruban supraconducteur | Presse et bassin chauffé : 1 bobinage de cuivre, 1 plaque de fer et 1 quartz rose → 16 rubans |
| Alliage de tungstène | Mixeur : 2 lingots de fer, 1 netherrack et 250 mB de lave → 1 lingot |
| Tuile de divertor | Déployeur : une plaque de tungstène sur une plaque de cuivre |
| Tuile de divertor en alliage | Déployeur : une plaque d'alliage de tungstène sur une plaque de cuivre |
| Divertor, pur ou en alliage | 7 tuiles identiques, 1 tuyau et 1 boîtier en tungstène → 4 |
| Module de contrôle | Assemblage séquentiel à partir d'un mécanisme de précision |

Les lingots deviennent des plaques sous la presse. Le tungstène et le fil de cuivre des autres mods conviennent aussi.

## Combustible

| Produit | Fabrication |
|---|---|
| Eau lourde | Mixeur chauffé : 1000 mB d'eau → 100 mB |
| Deutérium | Électrolyseur, deux blocs au-dessus d'un bassin : eau lourde → autant de deutérium, jusqu'à 20 mB/s à 256 RPM |
| Poudre de lithium | Mixeur chauffé : 1 bloc d'argile et 250 mB d'eau → 1 poudre |
| Premier tritium | Mixeur surchauffé : 1 poudre de lithium et 100 mB de deutérium → 25 mB |
| Tritium | Ports de couverture du réacteur : 1 poudre → 100 mB |

Un injecteur à 128 RPM consomme 5 mB/s de chaque gaz. Le mixeur surchauffé ne sert qu'au démarrage : il faut environ 300 mB de tritium pour un premier allumage. Ensuite, trois ports de couverture par injecteur en produisent autant que le réacteur en brûle, et chacun au-delà donne un surplus.

Une pompe peut injecter le deutérium et le tritium dans n'importe quelle paroi, qui les partage entre tous les injecteurs. Les ports de couverture d'un même réacteur partagent leur lithium et leur tritium : on peut remplir l'un et vider l'autre. Ils reçoivent le lithium par entonnoir ou tapis roulant et se vident par tuyau, de n'importe quel côté. L'injecteur et l'électrolyseur se raccordent partout sauf du côté de l'arbre.

## Entretien et déchets

Le plasma use les divertors. Il y a deux façons de s'en occuper :

- **Divertors purs** : ils demandent beaucoup de tungstène, mais ne s'usent jamais et se passent de port de divertor.
- **Divertors en alliage** : ils s'usent, et un **port de divertor** les répare. Sa jauge montre leur usure.

On peut mélanger les deux : l'usure est proportionnelle au nombre de divertors en alliage. Avec de l'alliage partout :

1. **Alimenter** le port en tuiles de divertor en alliage, par entonnoir ou tapis roulant. Dès que l'usure atteint 50 %, il en utilise une, qui répare 25 %. Il en faut une toutes les 5 minutes à puissance nominale dans un petit réacteur, plus souvent dans les grands.
2. **Évacuer** les tuiles activées, que le port rend de la même façon. S'il en contient 64, il ne répare plus rien.
3. **Refroidir** : le château de refroidissement garde 9 objets, 10 minutes chacun, et ne les rend qu'une fois inoffensifs.
4. **Recycler** : roues de concassage, 1 tuile usée → 6 pépites de fer et 35 % de chances d'obtenir 3 pépites de cuivre.

À 100 % d'usure, ce sont les parois qui s'abîment. Toutes les 5 minutes à puissance nominale, l'une d'elles devient un boîtier activé et le réacteur s'arrête proprement jusqu'à son remplacement. Un boîtier activé se refroidit aussi dans le château et rend 2 tuiles usées. Si le verre est touché, il est détruit.

Un comparateur sur le port de divertor lit l'usure. Transporter un objet activé sur soi donne faim et affaiblit, sans tuer.

### Hélium

La fusion laisse de l'hélium, qui étouffe le plasma. Les **pompes à vide** font d'abord le vide dans la chambre (20 secondes à 256 RPM), puis retirent cet hélium tant qu'elles tournent. Sans elles, le plasma s'éteint en 2 à 3 minutes. L'hélium sort par les ports de divertor, où des tuyaux peuvent le récupérer. Ce qui déborde part dans l'air. Il sert à refroidir les aimants : voir ci-dessous.

### Aimants supraconducteurs

Une amélioration facultative, pour **plus que doubler la puissance** d'un réacteur déjà construit :

1. **Ruban supraconducteur** : clic droit sur une bobine. Elle devient supraconductrice, et toutes celles qui lui sont attachées aussi, un ruban chacune, pris dans tout l'inventaire. S'il en manque, un nouveau clic sur n'importe laquelle continue. Il faut équiper tous les aimants : 545 rubans pour un petit réacteur, 699 pour un compact, 1161 pour un standard et 2031 pour un géant.
2. **Liquéfacteur d'hélium**, posé sur un **cryostat** : il rend liquide l'hélium pompé au port de divertor. Les cryostats collés n'en font qu'un, même empilés, et la vitre montre le niveau.
3. **Boucle de froid** : une pompe amène l'hélium liquide à n'importe quelle bobine, et une autre renvoie le gaz au liquéfacteur. Rien ne se perd.

Un petit réacteur utilise 2 mB d'hélium par tick, et un géant 16. Un liquéfacteur en traite 4 à 256 RPM.

Une fois froids, en 40 secondes, les aimants retiennent 80 % de pression en plus : l'injecteur peut tourner à 256 RPM. Un petit réacteur nourrit alors 9 blocs de turbine, soit une de 3×3, et les alimentations de bobines demandent 8 fois moins de SU. Sans hélium, ces aimants valent ceux en cuivre : on peut donc les poser avant d'avoir de quoi les refroidir, en laissant l'injecteur sous 160 RPM.

**Si le froid manque** en marche, l'alarme sonne, puis le réacteur s'arrête tout seul en une demi-minute, sans rien casser.

Pour l'essayer en mode créatif :

```
/place template createfusion:superconducting_power_plant
```

### Conduite

| Réglage | Effet |
|---|---|
| Vitesse des alimentations de bobines | Confinement. En dessous de 70 %, le plasma ne tient pas |
| Vitesse de l'injecteur | Densité, donc puissance. Avec le nombre prévu d'injecteurs et les alimentations à fond, la plage stable va d'environ 80 à 160 RPM, et jusqu'à 256 avec des aimants supraconducteurs froids |
| Vitesse des pompes à vide | Hélium retiré. Le quart de la vitesse suffit une fois le plasma allumé |
| Redstone sur le contrôleur ou un pupitre | Arrêt sans danger, et réarmement après une surchauffe |
| Comparateur sur le contrôleur ou un pupitre | Pression, 15 étant la limite |

Trop peu de combustible, et le plasma s'éteint doucement. Au-delà de 100 % de pression, il devient instable puis s'effondre : le réacteur s'arrête et perd 3 blocs de paroi (jusqu'à 4 fois plus pour les grands), sans autre dégât.

### Salle de contrôle

Le contrôleur reste dans la paroi, mais le **pupitre de contrôle** se pose où l'on veut, jusqu'à 128 blocs plus loin : un clic sur le contrôleur avec le pupitre en main, puis on le pose. Son écran montre l'état du réacteur, sa pression, sa puissance et sa température, ou le vide et la charge tant que le plasma n'est pas allumé. Des lunettes d'ingénieur y donnent tout le détail. Un clic autorise le redémarrage. On peut en relier autant que l'on veut à un même réacteur.

Si un signal de redstone arrête le réacteur depuis un pupitre, il reste arrêté jusqu'à ce que ce signal soit coupé, ou le pupitre cassé.

Les **liens d'affichage** de Create, posés contre le contrôleur ou un pupitre, envoient à un tableau, un panneau ou des tubes Nixie : l'état complet, la température, la pression ou la puissance, ces deux dernières en pourcentage ou en barre.

Le contrôleur et le pupitre doivent tous deux être dans des chunks chargés. Sinon, l'écran indique « Pas de signal ».

Deux salles prêtes à l'emploi, avec leurs réacteurs, à poser en mode créatif : une centrale, puis deux centrales côte à côte, dont une supraconductrice.

```
/place template createfusion:control_room
```

```
/place template createfusion:twin_control_room
```

La puissance, la portée des pupitres, les dégâts, la durée des tuiles, le refroidissement et les radiations se règlent dans `createfusion-server.toml`.

## Développement

Il faut un JDK 21.

| Commande | Effet |
|---|---|
| `./gradlew runClient` | Lance le jeu avec le mod et Create |
| `./gradlew build` | Produit le `.jar` dans `build/libs/` |
| `./gradlew runGameTestServer` | Lance les tests en jeu |
| `./gradlew test` | Lance les tests de la simulation du plasma |
| `python3 tools/create_look.py` | Redessine les blocs dans le style de Create |
| `python3 tools/turbine_models.py` | Refait les modèles de l'échangeur, du port de divertor et de l'ouverture sous la turbine |
| `python3 tools/boiling_water.py` | Refait les bulles de l'eau des chaudières |
| `python3 tools/turbine_rotor.py` | Refait les hélices de la turbine, leurs supports et leurs textures |
| `python3 tools/import_textures.py <dossier>` | Importe des textures en pixel art agrandies, en retrouvant leur grille de 16, 24 ou 32 pixels |
| `python3 tools/cryostat_look.py` | Redessine le cryostat, sa grande vitre et sa trappe |
| `python3 tools/liquefier_look.py` | Redessine le liquéfacteur d'hélium et refait ses modèles en relief |
| `python3 tools/ports_look.py` | Redessine les quatre machines de la paroi et refait leurs modèles |
| `python3 tools/desk_look.py` | Redessine le pupitre de contrôle et refait ses modèles |
| `python3 tools/cask_look.py` | Redessine le fût de refroidissement |
| `python3 tools/blanket_port_look.py` | Redessine le port de couverture |
| `python3 tools/electrolyzer_look.py` | Redessine l'électrolyseur et refait ses modèles |
| `python3 tools/fluid_look.py` | Redessine les fluides, au repos et en mouvement |
| `python3 tools/wire_drawer_look.py` | Redessine la tréfileuse et refait ses modèles |
| `python3 tools/coil_look.py` | Redessine les bobines |
| `python3 tools/connected_textures.py` | Refait les textures connectées (à relancer après un changement de tuile) |
| `./gradlew runData` | Régénère `src/generated/resources` (à relancer après l'ajout d'un bloc) |

## Feuille de route

- [x] **0.1 Socle** : projet Gradle, blocs, tests, CI
- [x] **0.2 Prototype** : tokamak de taille fixe, combustible simplifié, sortie en SU
- [x] **0.3 Combustible** : deutérium, lithium, tritium
- [x] **0.4 Déchets** : usure du revêtement et des parois, activation, recyclage
- [x] **0.5 Finition** : rendu du plasma, sons, Ponder, JEI
- [x] **0.6 Grandeur nature** : vrai tore en quatre tailles, aimants, solénoïde, plan de construction, tungstène et acier
- [x] **0.7 Vapeur** : cendres d'hélium, pompe à vide, eau dans les parois, chaudières, turbines et collecteurs de vapeur
- [x] **0.8 Froid** : hélium liquide, bobines supraconductrices, cryostat
- [x] **0.9 Refonte** : chaudière de Create chauffée par des échangeurs, grandes turbines, divertors purs ou en alliage, textures dans le style de Create
- [x] **1.0** : équilibrage, configuration, salle de contrôle, multijoueur

## Licence

[MIT](LICENSE)
