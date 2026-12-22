# Create: Fusion

Addon de fusion nucléaire pour [Create](https://modrinth.com/mod/create) : allumer un plasma, le garder allumé, et transformer sa chaleur en rotation.

**État : 0.5.** Le tokamak fonctionne, tout se fabrique en survie, et le combustible comme l'entretien sont automatisables. Les textures sont provisoires.

En jeu, les tutoriels Ponder (touche W ou Z sur un bloc du mod) montrent comment construire le réacteur, l'allumer, produire le combustible et gérer les déchets. JEI est facultatif : il affiche ce que fait chaque machine.

## Prérequis

- Minecraft 1.21.1 avec NeoForge 21.1.219 ou plus récent
- Create 6.0.10 ou plus récent (6.0.x)

## Essayer le réacteur

En mode créatif, cette commande pose un tokamak complet, prêt à être raccordé :

```
/place template createfusion:tokamak
```

1. Placer des moteurs créatifs de Create devant les quatre bobines et le chauffage, à 256 RPM, et devant l'injecteur, à 128 RPM.
2. Remplir l'injecteur de deutérium et de tritium, avec les seaux ou par des tuyaux. À cette vitesse, un seau de chaque dure un peu plus de 3 minutes.
3. Mettre de la poudre de lithium dans les couvertures, sur les côtés.
4. Regarder le contrôleur avec les lunettes d'ingénieur. Le plasma s'allume en 30 à 40 secondes.
5. Une fois l'état « En fusion » stable, le chauffage peut être arrêté.

## Combustible

| Produit | Fabrication |
|---|---|
| Eau lourde | Mixeur chauffé : 1000 mB d'eau → 100 mB |
| Deutérium | Électrolyseur : eau lourde → autant de deutérium, jusqu'à 20 mB/s à 256 RPM |
| Poudre de lithium | Mixeur chauffé : 1 bloc d'argile et 250 mB d'eau → 1 poudre |
| Premier tritium | Mixeur surchauffé : 1 poudre de lithium et 100 mB de deutérium → 25 mB |
| Tritium | Couvertures au lithium du réacteur : 1 poudre → 100 mB |

Un réacteur à 128 RPM consomme 5 mB/s de chaque gaz. Le mixeur surchauffé ne sert qu'au démarrage : il faut environ 300 mB de tritium pour un premier allumage. Ensuite, six couvertures en produisent autant que le réacteur en brûle, et chacune au-delà donne un surplus.

Les couvertures reçoivent le lithium par entonnoir ou tapis roulant et se vident par tuyau, de n'importe quel côté. L'injecteur et l'électrolyseur se raccordent partout sauf du côté de l'arbre.

## Entretien et déchets

Les neutrons usent le réacteur. Le **divertor** encaisse cette usure sur des plaques remplaçables :

1. **Fabriquer** des plaques de revêtement : presse et bassin, 2 plaques de fer et 1 plaque robuste → 2 plaques de revêtement.
2. **Alimenter** le divertor par entonnoir ou tapis roulant. Une plaque dure 5 minutes à puissance nominale.
3. **Évacuer** les plaques activées, que le divertor rend de la même façon. S'il en contient 64, il ne protège plus rien.
4. **Refroidir** : le château de refroidissement garde 9 objets, 10 minutes chacun, et ne les rend qu'une fois inoffensifs.
5. **Recycler** : roues de concassage, 1 plaque usée → 6 pépites de fer et 35 % de chances d'obtenir de l'obsidienne en poudre.

Sans divertor ou sans plaque, ce sont les parois qui s'usent. Toutes les 5 minutes à puissance nominale, l'une d'elles devient une paroi activée et le réacteur s'arrête proprement jusqu'à son remplacement. Une paroi activée se refroidit aussi dans le château et rend 2 plaques usées. Si le verre est touché, il est détruit.

Un comparateur sur le divertor lit les plaques en réserve. Transporter un objet activé sur soi donne faim et affaiblit, sans tuer.

### Structure

Vue de dessus. Le contrôleur (`C`) se place au milieu d'un côté, et un clic droit dessus indique ce qui manque.

```
sol et toit        étage du milieu
                    . o o o o o .
  # # # # #         o           o      #  paroi ou verre
  # # # # #         o   # # #   o      o  paroi, verre ou pièce de réacteur
  # # # # #         o   # # #   o         (espace) chambre à plasma, vide
  # # # # #         o   # # #   o      .  sans importance
  # # # # #         o           o
                    . o o C o o .
```

Une couverture au lithium ou un divertor peut remplacer n'importe quelle paroi. Le dessus et le dessous de l'anneau du milieu restent libres pour les tuyaux.

Il faut au moins 4 bobines, 1 chauffage, 1 injecteur et 1 turbine, l'arbre tourné vers l'extérieur.

### Conduite

| Réglage | Effet |
|---|---|
| Vitesse des bobines | Confinement. En dessous de 70 %, le plasma ne tient pas |
| Vitesse de l'injecteur | Densité, donc puissance. Avec un seul injecteur et les bobines à fond, la plage stable va d'environ 80 à 160 RPM |
| Redstone sur le contrôleur | Arrêt sans danger |
| Comparateur sur le contrôleur | Pression, 15 étant la limite |

Trop peu de combustible, et le plasma s'éteint doucement. Au-delà de 100 % de pression, il devient instable puis s'effondre : le réacteur s'arrête et perd 3 blocs de paroi, sans autre dégât.

À puissance nominale, les turbines se partagent environ 4,2 millions de SU. Cette valeur, les dégâts, la durée des plaques, le refroidissement et les radiations se règlent dans `createfusion-server.toml`.

## Développement

Il faut un JDK 21.

| Commande | Effet |
|---|---|
| `./gradlew runClient` | Lance le jeu avec le mod et Create |
| `./gradlew build` | Produit le `.jar` dans `build/libs/` |
| `./gradlew runGameTestServer` | Lance les tests en jeu |
| `./gradlew test` | Lance les tests de la simulation du plasma |
| `./gradlew runData` | Régénère `src/generated/resources` (à relancer après l'ajout d'un bloc) |

## Feuille de route

- [x] **0.1 Socle** : projet Gradle, blocs, tests, CI
- [x] **0.2 Prototype** : tokamak de taille fixe, combustible simplifié, sortie en SU
- [x] **0.3 Combustible** : deutérium, lithium, tritium
- [x] **0.4 Déchets** : usure du revêtement et des parois, activation, recyclage
- [x] **0.5 Finition** : rendu du plasma, sons, Ponder, JEI
- [ ] **1.0** : équilibrage, configuration, tests en multijoueur

## Licence

[MIT](LICENSE)
