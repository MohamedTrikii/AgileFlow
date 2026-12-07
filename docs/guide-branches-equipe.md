# Guide de l'équipe — travailler sur AgileFlow

Dans les exemples, la tâche est **TS-09 Traçabilité**, issue **#83**. Remplace par la tienne.

## 1. Le principe

```
develop  ● Task 32 ──────────────────────── ● Task 33 ──── ● Task 34
              └── TS-09-traceability ──┘   (PR, CI, revue)
main     ● Sprint 2 — v0.2.0 ─────────────────────────────── ● Sprint 3 — v0.3.0
```

1. **Une branche par tâche**, créée depuis la dernière `develop` : `TS-09-traceability`, `US-12-report-bug`.
2. Tu y fais les **6 commits d'étape**, puis tu ouvres **une PR de cette branche vers `develop`**.
3. **Un autre membre** relit et approuve. Jamais l'auteur.
4. La tâche entre dans `develop` comme **un seul commit numéroté** : `Task 33 — TS-09 … (#83)`, qui explique
   la tâche et liste ses commits d'étape (`scripts/git/integrate-task.sh`). La branche est ensuite supprimée.
5. En fin de sprint, `main` reçoit **un seul commit** : `Sprint 3 — v0.3.0`, avec le même contenu que
   `develop` (section 10).

> **Depuis le 6 décembre 2026**, l'équipe a délégué les tâches restantes à Mohamed. Comme personne d'autre ne
> peut relire, il intègre sa propre tâche, seulement quand **toute la CI est verte**. Le 7 décembre 2026,
> l'historique de `develop` et de `main` a été réécrit dans ce format, et les branches par membre
> (`mohamed`, `amina`, `molka`, `tasnime`) ont été remplacées par une branche par tâche : un commit `Task NN`
> est construit à partir des fichiers relus, donc une branche qui dure plus d'une tâche s'écarterait de
> `develop` et demanderait un `push --force`. Les anciennes branches restent intactes.

## 2. Le board

| Colonne | Veut dire |
|---|---|
| `To do` | Dans le sprint, pas commencée |
| `In progress` | Tu codes dessus (2 cartes au maximum) |
| `In review` | Une PR est ouverte |
| `Done` | La tâche est sur `develop` (commit `Task NN`) |

## 3. Une seule fois : le dépôt

```bash
git clone https://github.com/MohamedTrikii/AgileFlow.git
cd AgileFlow
```

## 4. Avant chaque tâche

```bash
git fetch origin
git switch -c TS-09-traceability origin/develop    # toujours depuis la dernière develop
```

## 5. Une tâche, étape par étape

**1. Commencer** : la carte passe en `In progress`, puis crée la branche (section 4).

**2. Coder** en suivant les 6 étapes ([engineering-standards.md](engineering-standards.md)). Chaque commit porte l'étape et le numéro :
```bash
git commit -m "docs(specs): US-02 users — step 1 specification (#83)" -m "Step: 1/6 Specification"
```

**3. Vérifier** : les critères d'acceptation marchent sur `docker compose up`, les tests passent, aucun `.env` commité.

**4. Pousser la branche et ouvrir la PR vers `develop`** (carte → `In review`) :
```bash
git push -u origin TS-09-traceability
gh pr create --base develop --head TS-09-traceability   --title "TS-09 Requirements traced to tests and delivery (#83)"   --body "Closes #83"   --reviewer MohamedTrikii
```
Ou sur GitHub : **New pull request → base `develop` ← `TS-09-traceability`**. Remplis le modèle.

## 6. Une PR par tâche

**Une tâche = une branche = une PR.** On n'attend jamais une tâche pas finie pour ouvrir sa PR. Si une tâche est
trop grosse pour être relue en 30 minutes, découpe-la dans le backlog.

## 7. La revue

**Le relecteur** (un autre membre) :
1. Vérifie que la CI est verte ✅.
2. Relit : critères d'acceptation → tests → conception → erreurs → sécurité → clean code.
3. Choisit **Request changes**, ou **Approve** ; puis la tâche entre dans `develop` :
   ```bash
   scripts/git/integrate-task.sh 33 "TS-09 Requirements traced to tests and delivery" 83 3 91
   git push origin develop
   ```
   La PR est fermée avec le lien du commit `Task 33`, l'issue fermée, la carte en `Done`.

**L'auteur** corrige dans sa branche, puis la PR se met à jour toute seule :
```bash
git commit -am "fix(team): reject blank name — step 4 errors (#18)" -m "Step: 4/6 Errors"
git push
```

**`develop` a bougé pendant la revue** : l'auteur remet sa branche à jour. Elle n'est qu'à lui, donc le
`--force-with-lease` est permis **sur sa branche de tâche seulement** :
```bash
git fetch origin
git rebase origin/develop       # corrige les conflits, puis git rebase --continue
git push --force-with-lease
```

**Après l'intégration** : supprime la branche (`git push origin --delete TS-09-traceability`, puis
`git branch -D TS-09-traceability`) et pars de la nouvelle `develop` pour la tâche suivante.

## 8. Le sprint

| Moment | Quoi |
|---|---|
| Sprint Planning | Chacun prend ses cartes (`To do`) |
| Daily | Fini / aujourd'hui / blocages / PR à relire |
| Avant-dernier jour | Plus de nouvelle tâche : on finit et on intègre |
| Sprint Review | Démo de `develop` au PO |
| Retrospective | 3 actions d'amélioration au maximum |
| Fin du sprint | Release : un commit `Sprint N — v0.N.0` sur `main`, tag et release GitHub (section 10) |

Une tâche pas finie retourne au backlog.

## 9. Les règles

| ✅ Toujours | ❌ Jamais |
|---|---|
| Une branche par tâche, depuis la dernière `develop` | Pousser sur `develop` ou `main` autre chose qu’un commit construit par `scripts/git/` |
| Le numéro `(#18)` dans chaque commit | Pousser sur la branche d'un autre |
| Une PR dès qu'une tâche est finie | Intégrer ta propre PR (sauf mode solo) |
| Rebaser ta branche si `develop` a bougé | Intégrer avec une CI rouge |
| Board à jour avant le Daily | `git push --force` sur `develop`, `main` ou la branche d'un autre ; committer `.env` ou un mot de passe |

En cas de doute : **ne force rien, demande à Mohamed.**

## 10. La release de fin de sprint

Après la Sprint Review, Mohamed publie l'incrément du sprint N en **un seul commit** sur `main`. Il a
exactement les fichiers de `develop`, son parent est le sprint précédent, et son message liste les tâches du
sprint :

```bash
scripts/git/release-sprint.sh 2       # 1. construit « Sprint 2 — v0.2.0 » et le tag v0.2.0
git log -1 main                        # 2. vérifie le message et la liste des tâches
git push origin main v0.2.0            # 3. publie main et le tag
gh release create v0.2.0 --verify-tag --notes-file notes.md
```

| Sprint | Tag |
|---|---|
| Sprint 1 | `v0.1.0` |
| Sprint 2 | `v0.2.0` |

Le commit de sprint ne contient que ce qui a été montré à la Sprint Review : **jamais** une nouvelle fonctionnalité de dernière minute.
