# Create: Fusion

Addon de fusion nucléaire pour [Create](https://modrinth.com/mod/create) : allumer un plasma, le garder allumé, et transformer sa chaleur en rotation.

**État : 0.2, prototype jouable.** On peut allumer un tokamak, le stabiliser, l'éteindre et en tirer de la rotation. Il n'y a pas encore de recettes : tout se prend en mode créatif. Les textures sont provisoires.

## Prérequis

- Minecraft 1.21.1 avec NeoForge 21.1.219 ou plus récent
- Create 6.0.10 ou plus récent (6.0.x)

## Essayer le réacteur

En mode créatif, cette commande pose un tokamak complet, prêt à être raccordé :

```
/place template createfusion:tokamak
```

1. Placer des moteurs créatifs de Create devant les quatre bobines et le chauffage, à 256 RPM, et devant l'injecteur, à 128 RPM.
2. Mettre des capsules de combustible dans l'injecteur, à la main ou avec un entonnoir. Une capsule dure environ une minute à cette vitesse.
3. Regarder le contrôleur avec les lunettes d'ingénieur. Le plasma s'allume en 30 à 40 secondes.
4. Une fois l'état « En fusion » stable, le chauffage peut être arrêté.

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

Il faut au moins 4 bobines, 1 chauffage, 1 injecteur et 1 turbine, l'arbre tourné vers l'extérieur.

### Conduite

| Réglage | Effet |
|---|---|
| Vitesse des bobines | Confinement. En dessous de 70 %, le plasma ne tient pas |
| Vitesse de l'injecteur | Densité, donc puissance. Avec un seul injecteur et les bobines à fond, la plage stable va d'environ 80 à 160 RPM |
| Redstone sur le contrôleur | Arrêt sans danger |
| Comparateur sur le contrôleur | Pression, 15 étant la limite |

Trop peu de combustible, et le plasma s'éteint doucement. Au-delà de 100 % de pression, il devient instable puis s'effondre : le réacteur s'arrête et perd 3 blocs de paroi, sans autre dégât.

À puissance nominale, les turbines se partagent environ 4,2 millions de SU. Cette valeur et les dégâts se règlent dans `createfusion-server.toml`.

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
- [ ] **0.3 Combustible** : deutérium, lithium, tritium
- [ ] **0.4 Déchets** : usure des parois, activation, recyclage
- [ ] **0.5 Finition** : rendu du plasma, sons, Ponder, JEI
- [ ] **1.0** : équilibrage, configuration, tests en multijoueur

## Licence

[MIT](LICENSE)
