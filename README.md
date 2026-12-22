# Create: Fusion

Addon de fusion nucléaire pour [Create](https://modrinth.com/mod/create) : allumer un plasma, le garder allumé, et transformer sa chaleur en rotation.

**État : 0.1, socle technique.** Les blocs du réacteur existent en mode créatif, mais n'ont encore ni recette ni comportement. Leurs textures sont provisoires.

## Prérequis

- Minecraft 1.21.1 avec NeoForge 21.1.219 ou plus récent
- Create 6.0.10 ou plus récent (6.0.x)

## Développement

Il faut un JDK 21.

| Commande | Effet |
|---|---|
| `./gradlew runClient` | Lance le jeu avec le mod et Create |
| `./gradlew build` | Produit le `.jar` dans `build/libs/` |
| `./gradlew runGameTestServer` | Lance les tests en jeu |
| `./gradlew runData` | Régénère `src/generated/resources` (à relancer après l'ajout d'un bloc) |

## Feuille de route

- [x] **0.1 Socle** : projet Gradle, blocs, tests, CI
- [ ] **0.2 Prototype** : tokamak de taille fixe, combustible simplifié, sortie en SU
- [ ] **0.3 Combustible** : deutérium, lithium, tritium
- [ ] **0.4 Déchets** : usure des parois, activation, recyclage
- [ ] **0.5 Finition** : rendu du plasma, sons, Ponder, JEI
- [ ] **1.0** : équilibrage, configuration, tests en multijoueur

## Licence

[MIT](LICENSE)
