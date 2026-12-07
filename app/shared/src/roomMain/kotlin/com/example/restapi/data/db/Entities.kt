package com.example.restapi.data.db

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation

/**
 * The schema is drawn from the JSON of https://dummyjson.com/recipes: a recipe, its numbers and its ingredients.
 *
 * Version 1 is deliberately a little careless (the next lab fixes it with migrations):
 *  - (fixed in version 2) the recipe had no `difficulty` column, although the JSON has it;
 *  - (fixed in version 3) the recipe name was called `title`;
 *  - (fixed in version 4) an ingredient was one `text` column such as "Fresh mozzarella cheese, sliced".
 */
@Entity(tableName = "recipe")
data class RecipeEntity(
    /** The id of the recipe on the server, so a recipe cannot be saved twice. */
    @PrimaryKey val id: Int,
    /** Was called `title` up to version 2 (renamed with a RenameColumn migration spec). */
    val name: String,
    val cuisine: String,
    val image: String,
    val rating: Double,
    /** Added in version 2. The rows saved before that get "Easy" from the database itself. */
    @ColumnInfo(defaultValue = "Easy") val difficulty: String,
)

/** 1:1 with [RecipeEntity]: the numbers of the recipe. */
@Entity(
    tableName = "recipe_details",
    foreignKeys = [ForeignKey(entity = RecipeEntity::class, parentColumns = ["id"], childColumns = ["recipeId"], onDelete = ForeignKey.CASCADE)],
)
data class RecipeDetailsEntity(
    @PrimaryKey val recipeId: Int,
    val servings: Int,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val caloriesPerServing: Int,
)

/** 1:N: a recipe has many ingredients. */
@Entity(
    tableName = "ingredient",
    foreignKeys = [ForeignKey(entity = RecipeEntity::class, parentColumns = ["id"], childColumns = ["recipeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("recipeId")],
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Int,
    val position: Int,
    /** Versions 1-3 had one `text` column: "Fresh mozzarella cheese, sliced". Version 4 splits it in two. */
    val name: String,
    /** What follows the first comma ("sliced"); empty when there is nothing to add. */
    val note: String,
)

/** The 1:1 relation. `details` is nullable: a recipe row can exist without its numbers. */
data class RecipeWithDetails(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["recipeId"]) val details: RecipeDetailsEntity?,
)

/** The 1:N relation. */
data class RecipeWithIngredients(
    @Embedded val recipe: RecipeEntity,
    @Relation(parentColumns = ["id"], entityColumns = ["recipeId"]) val ingredients: List<IngredientEntity>,
)
