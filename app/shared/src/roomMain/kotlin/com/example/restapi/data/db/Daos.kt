package com.example.restapi.data.db

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * The DAO of the recipe aggregate. It also owns the inserts of the child tables, because saving a recipe
 * writes three tables and must happen in one transaction (an open `@Transaction` function of an abstract DAO).
 */
@Dao
abstract class RecipeDao {

    @Upsert
    abstract suspend fun upsertRecipe(recipe: RecipeEntity)

    @Upsert
    abstract suspend fun upsertDetails(details: RecipeDetailsEntity)

    @Insert
    abstract suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    @Query("DELETE FROM ingredient WHERE recipeId = :recipeId")
    abstract suspend fun deleteIngredientsOf(recipeId: Int)

    /** Children go away together with the recipe (ON DELETE CASCADE). */
    @Query("DELETE FROM recipe WHERE id = :id")
    abstract suspend fun deleteById(id: Int)

    @Query("SELECT COUNT(*) FROM recipe WHERE id = :id")
    abstract suspend fun count(id: Int): Int

    @Query("SELECT id FROM recipe")
    abstract fun observeIds(): Flow<List<Int>>

    @Query("SELECT * FROM recipe ORDER BY title")
    abstract fun observeAll(): Flow<List<RecipeEntity>>

    /** 1:1 */
    @Transaction
    @Query("SELECT * FROM recipe ORDER BY title")
    abstract fun observeRecipeWithDetails(): Flow<List<RecipeWithDetails>>

    /** 1:N */
    @Transaction
    @Query("SELECT * FROM recipe ORDER BY title")
    abstract fun observeRecipeWithIngredients(): Flow<List<RecipeWithIngredients>>

    /** Saves the whole aggregate or nothing. */
    @Transaction
    open suspend fun save(recipe: RecipeEntity, details: RecipeDetailsEntity, ingredients: List<IngredientEntity>) {
        upsertRecipe(recipe)
        upsertDetails(details)
        deleteIngredientsOf(recipe.id)
        insertIngredients(ingredients)
    }
}

@Dao
interface RecipeDetailsDao {
    @Upsert
    suspend fun upsert(details: RecipeDetailsEntity)

    @Update
    suspend fun update(details: RecipeDetailsEntity)

    @Query("DELETE FROM recipe_details WHERE recipeId = :recipeId")
    suspend fun deleteById(recipeId: Int)

    @Query("SELECT * FROM recipe_details")
    fun observeAll(): Flow<List<RecipeDetailsEntity>>
}

@Dao
interface IngredientDao {
    @Insert
    suspend fun insert(ingredient: IngredientEntity): Long

    @Update
    suspend fun update(ingredient: IngredientEntity)

    @Query("DELETE FROM ingredient WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM ingredient ORDER BY recipeId, position")
    fun observeAll(): Flow<List<IngredientEntity>>
}
