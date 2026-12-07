# Lab 10: Room migrations 1 → 4

The code of every step is a patch. Why patches: Room can migrate only from a schema that already exists as a file
(`app/shared/schemas/com.example.restapi.data.db.RecipeDatabase/<N>.json`), and that file is written by **building
the project at that version**. So each step is: apply the patch → build → commit the new `N.json`.

> One change - one version. After each step build the project, commit the new `<N>.json`
> and run the app on the **old database file** - the data must stay.

## Step 0 (lab 9 = version 1; commit numbers continue after [16])

```
git pull
./gradlew :app:desktopApp:run          # creates the database and app/shared/schemas/.../1.json
git add app/shared/schemas && git commit -m "[17] Room schema 1.json"
```
Save a couple of recipes with the heart, so there is data in `~/.recipe_book/recipes.db`. Close the app.

## Step 1: 1 → 2, a new column with a default (automatic migration)

```
git apply docs/migrations/0001-*.patch
./gradlew :app:desktopApp:run          # opens the old file; the saved recipes are there, difficulty = Easy
git add -A && git commit -m "[18] Room 1 -> 2: difficulty column (auto migration), 2.json"
```
`RecipeEntity.difficulty` has `@ColumnInfo(defaultValue = "Easy")`, the database has
`autoMigrations = [AutoMigration(from = 1, to = 2)]`.

## Step 2: 2 → 3, a renamed column (AutoMigrationSpec)

First do the rename **without** the specification and read the error: Room cannot tell "renamed" from
"dropped + added". For that, in `Entities.kt` rename `title` to `name` only (and the places that use it) and build.
Then the patch adds what the error asks for:

```
git apply docs/migrations/0002-*.patch
./gradlew :app:desktopApp:run
git add -A && git commit -m "[19] Room 2 -> 3: title renamed to name (AutoMigrationSpec), 3.json"
```
`@RenameColumn(tableName = "recipe", fromColumnName = "title", toColumnName = "name") class Migration2To3 : AutoMigrationSpec`

## Step 3: 3 → 4, a manual migration (data is converted)

An ingredient was one text, `"Fresh mozzarella cheese, sliced"`; now it is `name` + `note`.
`MIGRATION_3_4` (in `Migrations.kt`): create the new table (SQL from `4.json`) → `INSERT … SELECT` with the conversion →
`DROP TABLE` the old one → `RENAME` → create the index. It is registered with `builder.addMigrations(MIGRATION_3_4)`.

```
git apply docs/migrations/0003-*.patch
./gradlew :app:desktopApp:run
git add -A && git commit -m "[20] Room 3 -> 4: ingredient split, manual migration, 4.json"
```
If Room says that the table does not match, compare the `CREATE TABLE` in `MIGRATION_3_4` with `createSql` of
`ingredient` in the generated `4.json` and copy it exactly.

## Tests

`app/shared/src/jvmTest/.../RecipeDatabaseMigrationTest.kt` (run: `./gradlew :app:shared:jvmTest`):

| Test | What it checks |
|---|---|
| `migrate1To2_…` | the old rows got the default value |
| `migrate2To3_…` | the data is in the renamed column |
| `migrate3To4_…` | the text is split, ids and links to the recipe are unchanged |
| `migrateAll_…` | a database made by version 1 opens in version 4 with the real DAOs |

The tests read the old schemas from `app/shared/schemas`, so they need all of `1.json … 4.json` in Git.
