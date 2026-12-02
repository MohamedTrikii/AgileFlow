# Guide de l'équipe — travailler dans sa branche

Ce guide explique comment chaque membre travaille sur AgileFlow pendant un sprint.

## Le principe

Chaque membre a **sa propre branche**, à son nom. Personne ne travaille directement sur `develop` ou `main`.

| Membre | Branche |
|---|---|
| Mohamed (@MohamedTrikii) | `mohamed` |
| Amina (@aminakallel) | `amina` |
| Molka (@MolkaBoukhris1) | `molka` |
| Tasnime (@Tasnimekammoun) | `tasnime` |

```
mohamed ─┐
amina   ─┤
molka   ─┼─► develop ──(fin de sprint)──► main
tasnime ─┘
```

1. Chaque tâche terminée est **mergée dans ta branche**, avec son nom et son numéro (ex. `US-03 Teams (#18)`).
2. À la **fin du sprint**, tu ouvres **une pull request de ta branche vers `develop`**.
3. Le lead relit et merge chaque branche dans `develop`, puis merge `develop` dans `main` (une fois par sprint).

---

## 1. Première fois : créer ta branche

À faire une seule fois (remplace `amina` par ton prénom) :

```bash
git clone https://github.com/MohamedTrikii/AgileFlow.git
cd AgileFlow
git fetch origin
git switch amina                       # si ta branche existe déjà sur GitHub
# sinon :
git switch -c amina origin/develop     # crée ta branche à partir de develop
git push -u origin amina
```

## 2. Début de sprint (et chaque matin) : te mettre à jour

Récupère ce que les autres ont déjà mergé dans `develop` :

```bash
git switch amina
git pull origin develop
git push
```

## 3. Pour chaque tâche

Exemple : la tâche **US-03 Teams**, issue **#18**.

**a. Sur le board** : déplace la carte de `To do` à `In progress`.

**b. Crée une branche de travail locale** à partir de ta branche (elle reste sur ton PC, tu ne la pousses jamais) :

```bash
git switch amina
git switch -c US-03-teams
```

**c. Code en suivant les 6 étapes** (voir [engineering-standards.md](engineering-standards.md)) : 1 Spécification → 2 Conception → 3 Clean code → 4 Erreurs → 5 Tests → 6 Sécurité.
Chaque commit contient le numéro de l'issue et l'étape :

```bash
git add .
git commit -m "feat(team): add Team entity and creation rule — step 2 design (#18)" -m "Step: 2/6 Design"
```

**d. Tâche terminée → merge dans ta branche, avec le nom et le numéro de la tâche :**

```bash
git switch amina
git merge --no-ff US-03-teams -m "US-03 Teams (#18)"
git branch -d US-03-teams
git push
```

**e. Sur le board** : déplace la carte en `In review`.

Puis tu passes à la tâche suivante (retour à l'étape **3.a**).

## 4. Fin du sprint : pull request vers `develop`

Quand toutes tes tâches du sprint sont mergées dans ta branche :

```bash
git switch amina
git pull origin develop      # récupère develop et règle les conflits chez toi
git push
```

Ouvre ensuite la pull request **`amina → develop`**, sur GitHub (*Pull requests → New → base: develop, compare: amina*) ou en ligne de commande :

```bash
gh pr create --base develop --head amina \
  --title "Sprint 1 — Amina: US-02, US-03, US-04" \
  --body "Closes #17
Closes #18
Closes #19"
```

- Mets une ligne `Closes #…` par tâche : les issues se ferment automatiquement au merge.
- La CI (build + tests) doit être verte.
- Le lead relit et merge. Les cartes passent en `Done`.
- Ta branche **n'est pas supprimée** : tu la gardes pour le sprint suivant (reprends à l'étape **2**).

## 5. Fin du sprint côté lead

Quand toutes les branches des membres sont mergées dans `develop` et que la démo marche (`docker compose up`), le lead merge **`develop → main`**. `main` contient donc un merge par sprint : Sprint 1, Sprint 2, …

---

## Les règles

- ✅ Tu travailles **seulement** dans ta branche (et dans tes branches de tâche locales).
- ✅ Chaque merge de tâche porte le **nom et le numéro** de la tâche : `US-03 Teams (#18)`.
- ✅ Chaque commit porte le **numéro de l'issue** : `(#18)`.
- ✅ Tu fais `git pull origin develop` souvent, pour avoir moins de conflits à la fin.
- ❌ Jamais de push sur `develop` ou `main`.
- ❌ Jamais de push sur la branche d'un autre membre.
- ❌ Jamais de `git push --force`.
- ❌ Jamais de fichier `.env` ni de mot de passe dans un commit.

## Résumé

| Quand | Quoi | Commande / action |
|---|---|---|
| Une fois | Créer ta branche | `git switch -c amina origin/develop` puis `git push -u origin amina` |
| Chaque matin | Te mettre à jour | `git pull origin develop` |
| Début de tâche | Carte → `In progress`, branche locale | `git switch -c US-03-teams` |
| Pendant la tâche | Commits avec numéro et étape | `git commit -m "… — step 2 design (#18)"` |
| Fin de tâche | Merge dans ta branche, carte → `In review` | `git merge --no-ff US-03-teams -m "US-03 Teams (#18)"` puis `git push` |
| Fin du sprint | PR de ta branche vers `develop` | `gh pr create --base develop --head amina` |
| Après le merge du lead | Cartes → `Done` | automatique avec `Closes #…` |
