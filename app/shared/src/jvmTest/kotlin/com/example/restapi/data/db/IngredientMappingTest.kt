package com.example.restapi.data.db

import kotlin.test.Test
import kotlin.test.assertEquals

/** The two small mappers of the database layer: "name, note" text <-> [IngredientEntity]. */
class IngredientMappingTest {

    @Test
    fun theFirstCommaSeparatesTheNameFromTheNote() {
        assertEquals("Fresh mozzarella cheese" to "sliced", splitIngredient("Fresh mozzarella cheese, sliced"))
    }

    @Test
    fun onlyTheFirstCommaCounts() {
        assertEquals("Onion" to "peeled, diced", splitIngredient("Onion, peeled, diced"))
    }

    @Test
    fun aTextWithoutACommaHasNoNote() {
        assertEquals("Flour" to "", splitIngredient("Flour"))
    }

    @Test
    fun spacesAroundThePartsAreTrimmed() {
        assertEquals("Salt" to "to taste", splitIngredient("  Salt  ,  to taste  "))
    }

    @Test
    fun fullTextJoinsNameAndNoteBack() {
        assertEquals("Salt, to taste", IngredientEntity(recipeId = 1, position = 0, name = "Salt", note = "to taste").fullText())
        assertEquals("Flour", IngredientEntity(recipeId = 1, position = 0, name = "Flour", note = "").fullText())
    }

    @Test
    fun splitAndJoinAreInverse() {
        val text = "Fresh mozzarella cheese, sliced"
        val (name, note) = splitIngredient(text)

        assertEquals(text, IngredientEntity(recipeId = 1, position = 0, name = name, note = note).fullText())
    }
}
