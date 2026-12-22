# Create: Fusion

Addon de fusion nucléaire pour [Create](https://modrinth.com/mod/create) : allumer un plasma, le garder allumé, et transformer sa chaleur en rotation.

**État : 0.6.0.** Un tokamak grandeur nature, à construire bloc par bloc en quatre tailles. Tout se fabrique en survie, et le combustible comme l'entretien sont automatisables.

En jeu, les tutoriels Ponder (touche W ou Z sur un bloc du mod) présentent chaque composant, puis montrent comment construire le réacteur, l'allumer, produire le combustible et gérer les déchets. JEI est facultatif : il affiche ce que fait chaque machine.

## Prérequis

- Minecraft 1.21.1 avec NeoForge 21.1.219 ou plus récent
- Create 6.0.10 ou plus récent (6.0.x)

## Construire le réacteur

1. Poser le **contrôleur**, à mi-hauteur du futur réacteur.
2. Régler la **taille** sur sa façade (maintenir le clic droit).
3. Clic droit avec la **clé** : le plan montre en fantôme les blocs à poser, une couche à la fois, et encadre en rouge ce qui gêne. Les lunettes d'ingénieur comptent ce qui reste.
4. Placer les **machines** sur la ceinture, à la place de parois : au plus un bloc au-dessus ou en dessous du contrôleur, l'arbre tourné vers l'extérieur.
5. Ouvrir des **hublots** : clic droit avec la clé sur une paroi.

| Taille | Dimensions | Blocs | Alimentations | Chauffages et injecteurs | Puissance |
|---|---|---|---|---|---|
| Petit | 19 × 11 | 1401 | 4 | 1 de chaque | ×1 (4,2 millions de SU) |
| Compact | 23 × 13 | 2151 | 6 | 2 | ×2 |
| Standard | 29 × 15 | 3525 | 8 | 3 | ×4 |
| Géant | 35 × 17 | 6183 | 12 | 4 | ×8 |

Il faut aussi au moins une turbine. Les ports de couverture et de divertor sont facultatifs.

| Composant | Rôle |
|---|---|
| Paroi de réacteur | Enceinte à vide. Le verre convient aussi |
| Couverture au lithium | Tapisse l'intérieur, sauf le fond |
| Divertor | Couvre le fond de la chambre |
| Bobines toroïdales | Entourent l'enceinte et tiennent le plasma |
| Bobines poloïdales | Quatre anneaux à plat qui façonnent le plasma |
| Solénoïde | Colonne centrale. Se charge en 20 secondes avant chaque allumage |

En mode créatif, cette commande pose un réacteur complet (`tokamak_small`, `tokamak_compact`, `tokamak_standard` ou `tokamak_giant`) :

```
/place template createfusion:tokamak_small
```

Pour l'essayer : des moteurs créatifs à 256 RPM devant les alimentations et le chauffage, à 128 RPM devant l'injecteur, puis du deutérium et du tritium dans l'injecteur. Le plasma s'allume environ une minute après.

## Matériaux

| Produit | Fabrication |
|---|---|
| Acier de réacteur | Mixeur chauffé : 3 lingots de fer, 1 charbon et 1 obsidienne en poudre → 3 lingots |
| Fil de cuivre | Tréfileuse : 1 plaque de cuivre → 8 fils |
| Bobinage de cuivre | 9 fils |
| Argile | Mixeur : 1 boue et 1 sable → 1 bloc |
| Céramique de lithium | Presse et bassin chauffé : 1 poudre de lithium et 2 boules d'argile → 2 |
| Tungstène pur | Minerai du Nether (pioche en diamant). Presse et bassin : 1 brut et 250 mB de lave → 1 lingot |
| Alliage de tungstène | Mixeur : 2 lingots de fer, 1 netherrack et 250 mB de lave → 1 lingot |
| Tuile de divertor | Déployeur : une plaque de tungstène, pur ou allié, sur une plaque de cuivre |
| Module de contrôle | Assemblage séquentiel à partir d'un mécanisme de précision |

Les lingots deviennent des plaques sous la presse. Les parois se font par 64 dans 21 établis mécaniques. L'acier, le tungstène et le fil de cuivre des autres mods conviennent aussi.

## Combustible

| Produit | Fabrication |
|---|---|
| Eau lourde | Mixeur chauffé : 1000 mB d'eau → 100 mB |
| Deutérium | Électrolyseur : eau lourde → autant de deutérium, jusqu'à 20 mB/s à 256 RPM |
| Poudre de lithium | Mixeur chauffé : 1 bloc d'argile et 250 mB d'eau → 1 poudre |
| Premier tritium | Mixeur surchauffé : 1 poudre de lithium et 100 mB de deutérium → 25 mB |
| Tritium | Ports de couverture du réacteur : 1 poudre → 100 mB |

Un injecteur à 128 RPM consomme 5 mB/s de chaque gaz. Le mixeur surchauffé ne sert qu'au démarrage : il faut environ 300 mB de tritium pour un premier allumage. Ensuite, trois ports de couverture par injecteur en produisent autant que le réacteur en brûle, et chacun au-delà donne un surplus.

Les ports de couverture reçoivent le lithium par entonnoir ou tapis roulant et se vident par tuyau, de n'importe quel côté. L'injecteur et l'électrolyseur se raccordent partout sauf du côté de l'arbre.

## Entretien et déchets

Les neutrons usent le réacteur. Le **port de divertor** encaisse cette usure sur des plaques remplaçables :

1. **Fabriquer** des plaques de revêtement : presse et bassin, 2 plaques d'alliage de tungstène et 1 plaque de cuivre → 2 plaques de revêtement.
2. **Alimenter** le port par entonnoir ou tapis roulant. Une plaque dure 5 minutes à puissance nominale dans un petit réacteur, moins dans les grands.
3. **Évacuer** les plaques activées, que le port rend de la même façon. S'il en contient 64, il ne protège plus rien.
4. **Refroidir** : le château de refroidissement garde 9 objets, 10 minutes chacun, et ne les rend qu'une fois inoffensifs.
5. **Recycler** : roues de concassage, 1 plaque usée → 6 pépites de fer et 35 % de chances d'obtenir 3 pépites de cuivre.

Une **plaque pure** (4 plaques de tungstène pur et 1 de cuivre) ne s'use jamais : une seule suffit, sans aucun déchet.

Sans port de divertor ou sans plaque, ce sont les parois qui s'usent. Toutes les 5 minutes à puissance nominale, l'une d'elles devient une paroi activée et le réacteur s'arrête proprement jusqu'à son remplacement. Une paroi activée se refroidit aussi dans le château et rend 2 plaques usées. Si le verre est touché, il est détruit.

Un comparateur sur le port de divertor lit les plaques en réserve. Transporter un objet activé sur soi donne faim et affaiblit, sans tuer.

### Conduite

| Réglage | Effet |
|---|---|
| Vitesse des alimentations de bobines | Confinement. En dessous de 70 %, le plasma ne tient pas |
| Vitesse de l'injecteur | Densité, donc puissance. Avec le nombre prévu d'injecteurs et les alimentations à fond, la plage stable va d'environ 80 à 160 RPM |
| Redstone sur le contrôleur | Arrêt sans danger |
| Comparateur sur le contrôleur | Pression, 15 étant la limite |

Trop peu de combustible, et le plasma s'éteint doucement. Au-delà de 100 % de pression, il devient instable puis s'effondre : le réacteur s'arrête et perd 3 blocs de paroi (jusqu'à 4 fois plus pour les grands), sans autre dégât.

Les turbines se partagent la puissance. Sa valeur, les dégâts, la durée des plaques, le refroidissement et les radiations se règlent dans `createfusion-server.toml`.

## Développement

Il faut un JDK 21.

| Commande | Effet |
|---|---|
| `./gradlew runClient` | Lance le jeu avec le mod et Create |
| `./gradlew build` | Produit le `.jar` dans `build/libs/` |
| `./gradlew runGameTestServer` | Lance les tests en jeu |
| `./gradlew test` | Lance les tests de la simulation du plasma |
| `python3 tools/connected_textures.py` | Refait les textures connectées (à relancer après un changement de tuile) |
| `./gradlew runData` | Régénère `src/generated/resources` (à relancer après l'ajout d'un bloc) |

## Feuille de route

- [x] **0.1 Socle** : projet Gradle, blocs, tests, CI
- [x] **0.2 Prototype** : tokamak de taille fixe, combustible simplifié, sortie en SU
- [x] **0.3 Combustible** : deutérium, lithium, tritium
- [x] **0.4 Déchets** : usure du revêtement et des parois, activation, recyclage
- [x] **0.5 Finition** : rendu du plasma, sons, Ponder, JEI
- [x] **0.6 Grandeur nature** : vrai tore en quatre tailles, aimants, solénoïde, plan de construction, tungstène et acier
- [ ] **0.7 Divertor** : cendres d'hélium, refroidissement à l'eau, vapeur, pompe à vide
- [ ] **0.8 Froid** : hélium liquide, bobines supraconductrices, cryostat
- [ ] **1.0** : équilibrage, configuration, tests en multijoueur

## Licence

[MIT](LICENSE)
