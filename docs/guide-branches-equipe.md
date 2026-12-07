# Guide de l'équipe — travailler sur AgileFlow

Dans les exemples, remplace `amina` par ton prénom.

## 1. Le principe

```
mohamed ─┐
amina   ─┤   tâche finie → PR relue        fin de sprint
molka   ─┼──────────────────────► develop ────────────────► main
tasnime ─┘   1 commit « Task NN »           1 commit « Sprint N — v0.N.0 »
```

1. Chacun travaille **seulement dans sa branche** : `mohamed`, `amina`, `molka`, `tasnime`.
2. Une tâche finie est **mergée dans ta branche** avec son nom et son numéro : `US-03 Teams (#18)`.
3. Tout de suite après, tu ouvres une **PR de ta branche vers `develop`**.
4. **Un autre membre** relit et approuve. Jamais l'auteur.
5. La tâche entre dans `develop` comme **un seul commit numéroté** : `Task 31 — TS-08 … (#41)`, qui explique
   la tâche et liste ses commits d'étape (`scripts/git/integrate-task.sh`).
6. En fin de sprint, `main` reçoit **un seul commit** : `Sprint 2 — v0.2.0`, avec le même contenu que `develop`
   (section 10).

> **Depuis le 6 décembre 2026**, l'équipe a délégué les tâches restantes à Mohamed. Il suit le même chemin
> (`mohamed` → PR → `develop`). Comme personne d'autre ne peut relire, il intègre sa propre tâche, seulement
> quand **toute la CI est verte**. Le 7 décembre 2026, l'historique de `develop` et de `main` a été réécrit
> dans ce format (une tâche = un commit numéroté, un sprint = un commit). Les branches `amina`, `molka` et `tasnime` restent intactes.

## 2. Le board

| Colonne | Veut dire |
|---|---|
| `To do` | Dans le sprint, pas commencée |
| `In progress` | Tu codes dessus (2 cartes au maximum) |
| `In review` | Une PR est ouverte |
| `Done` | PR mergée dans `develop` |

## 3. Une seule fois : ta branche

```bash
git clone https://github.com/MohamedTrikii/AgileFlow.git
cd AgileFlow
git switch amina                        # si elle existe déjà
git switch -c amina origin/develop      # sinon, crée-la
git push -u origin amina
```

## 4. Chaque matin

```bash
git switch amina
git pull origin develop
git push
```

## 5. Une tâche, étape par étape

Exemple : **US-03 Teams**, issue **#18**.

**1. Commencer** : la carte passe en `In progress`, puis crée une branche de tâche locale (jamais poussée) :
```bash
git switch amina
git switch -c US-03-teams
```

**2. Coder** en suivant les 6 étapes ([engineering-standards.md](engineering-standards.md)). Chaque commit porte l'étape et le numéro :
```bash
git commit -m "feat(team): add Team entity — step 2 design (#18)" -m "Step: 2/6 Design"
```

**3. Vérifier** : les critères d'acceptation marchent sur `docker compose up`, les tests passent, aucun `.env` commité.

**4. Merger la tâche dans ta branche**, avec son nom et son numéro :
```bash
git switch amina
git merge --no-ff US-03-teams -m "US-03 Teams (#18)"
git branch -d US-03-teams
git push
```

**5. Ouvrir la PR vers `develop`** (carte → `In review`) :
```bash
gh pr create --base develop --head amina \
  --title "US-03 Teams (#18)" \
  --body "Closes #18" \
  --reviewer MohamedTrikii
```
Ou sur GitHub : **New pull request → base `develop` ← `amina`**. Ajoute le relecteur et remplis le modèle.

## 6. Une PR par tâche, ou plusieurs tâches ensemble ?

- **Par défaut : une tâche = une PR.**
- **Plusieurs tâches dans une PR** seulement si elles sont **toutes finies**, **liées ou finies le même jour**, et que la PR reste **courte** (3 tâches maximum) :
  ```bash
  gh pr create --base develop --head amina \
    --title "US-03 Teams, US-04 Members (#18, #19)" \
    --body "Closes #18
  Closes #19" \
    --reviewer MohamedTrikii
  ```
- On n'attend **jamais** une tâche pas finie, et **une seule PR ouverte** à la fois par membre.

## 7. La revue

**Le relecteur** (un autre membre) :
1. Vérifie que la CI est verte ✅.
2. Relit : critères d'acceptation → tests → conception → erreurs → sécurité → clean code.
3. Choisit **Request changes**, ou **Approve** ; puis la tâche entre dans `develop` :
   `scripts/git/integrate-task.sh <NN> "<titre>" <issue> <sprint> <pr>` puis `git push origin develop`.
   La PR est fermée avec le lien du commit `Task NN`.

**L'auteur** corrige dans sa branche, puis la PR se met à jour toute seule :
```bash
git switch amina
git commit -am "fix(team): reject blank name — step 4 errors (#18)" -m "Step: 4/6 Errors"
git push
```

**Conflit avec `develop`** : l'auteur le règle chez lui.
```bash
git switch amina
git pull origin develop      # corrige les fichiers en conflit
git add .
git commit -m "chore: merge develop into amina"
git push
```

**Après le merge** : la carte passe en `Done`. Ne supprime pas ta branche, et fais `git pull origin develop`.

## 8. Le sprint

| Moment | Quoi |
|---|---|
| Sprint Planning | Chacun prend ses cartes (`To do`) |
| Daily | Fini / aujourd'hui / blocages / PR à relire |
| Avant-dernier jour | Plus de nouvelle tâche : on finit et on merge |
| Sprint Review | Démo de `develop` au PO |
| Retrospective | 3 actions d'amélioration au maximum |
| Fin du sprint | Release : un commit `Sprint N — v0.N.0` sur `main`, tag et release GitHub (section 10) |

Une tâche pas finie retourne au backlog.

## 9. Les règles

| ✅ Toujours | ❌ Jamais |
|---|---|
| Travailler dans ta branche | Pousser sur `develop` ou `main` |
| Le numéro `(#18)` dans chaque commit | Pousser sur la branche d'un autre |
| Une PR dès qu'une tâche est finie | Merger ta propre PR |
| `git pull origin develop` chaque matin | Merger avec une CI rouge |
| Board à jour avant le Daily | `git push --force`, committer `.env` ou un mot de passe |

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
