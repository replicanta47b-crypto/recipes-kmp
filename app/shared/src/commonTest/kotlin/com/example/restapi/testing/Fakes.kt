package com.example.restapi.testing

import com.example.restapi.domain.auth.AuthRepository
import com.example.restapi.domain.auth.User
import com.example.restapi.domain.common.AppError
import com.example.restapi.domain.common.AppResult
import com.example.restapi.domain.onboarding.OnboardingRepository
import com.example.restapi.domain.recipes.Recipe
import com.example.restapi.domain.recipes.RecipeFacets
import com.example.restapi.domain.recipes.RecipePage
import com.example.restapi.domain.recipes.RecipeRepository
import com.example.restapi.domain.recipes.RecipeSort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * Hand-written fakes shared by the ViewModel tests. They record the calls, so a test can check
 * not only the state of the screen but also what the screen asked the layers below to do.
 */

internal val sampleUser = User(id = 1, username = "emilys", firstName = "Emily", lastName = "Johnson", email = "emily@example.com")

internal fun sampleRecipe(
    id: Int,
    name: String = "Recipe $id",
    difficulty: String = "Easy",
    ingredients: List<String> = listOf("Flour", "Fresh mozzarella cheese, sliced"),
) = Recipe(
    id = id,
    name = name,
    ingredients = ingredients,
    instructions = listOf("Mix", "Bake"),
    prepTimeMinutes = 10,
    cookTimeMinutes = 20,
    servings = 4,
    difficulty = difficulty,
    cuisine = "Italian",
    caloriesPerServing = 300,
    mealTypes = listOf("Dinner"),
    image = "https://example.com/$id.png",
    rating = 4.5,
    reviewCount = 12,
)

internal class FakeAuthRepository(
    var loginResult: AppResult<User> = AppResult.Success(sampleUser),
    var registerResult: AppResult<User> = AppResult.Success(sampleUser),
    var currentUserResult: AppResult<User> = AppResult.Success(sampleUser),
    var authorized: Boolean = false,
) : AuthRepository {
    var loginCalls = 0
    var registerCalls = 0
    var logoutCalls = 0
    var lastRegistration: List<String>? = null

    override suspend fun login(username: String, password: String): AppResult<User> {
        loginCalls++
        return loginResult
    }

    override suspend fun register(username: String, password: String, email: String, firstName: String, lastName: String): AppResult<User> {
        registerCalls++
        lastRegistration = listOf(username, password, email, firstName, lastName)
        return registerResult
    }

    override suspend fun getCurrentUser(): AppResult<User> = currentUserResult
    override suspend fun isAuthorized(): Boolean = authorized
    override suspend fun logout() {
        logoutCalls++
    }
}

internal class FakeOnboardingRepository(var completed: Boolean = false) : OnboardingRepository {
    var writes = 0

    override fun isOnboardingCompleted(): Boolean = completed
    override fun setOnboardingCompleted(completed: Boolean) {
        writes++
        this.completed = completed
    }
}

internal class FakeRecipeRepository(
    var recipeResult: (Int) -> AppResult<Recipe> = { AppResult.Success(sampleRecipe(it)) },
    var facetsResult: AppResult<RecipeFacets> = AppResult.Success(RecipeFacets()),
) : RecipeRepository {
    var getRecipeCalls = 0
    var facetsCalls = 0

    override suspend fun getRecipesPage(query: String, sort: RecipeSort, limit: Int, skip: Int): AppResult<RecipePage> =
        AppResult.Failure(AppError.Unknown)

    override suspend fun getFacets(): AppResult<RecipeFacets> {
        facetsCalls++
        return facetsResult
    }

    override suspend fun getRecipe(id: Int): AppResult<Recipe> {
        getRecipeCalls++
        return recipeResult(id)
    }
}

/** ViewModels use `viewModelScope` (Dispatchers.Main), so tests replace Main with a dispatcher that runs at once. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun installTestMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

@OptIn(ExperimentalCoroutinesApi::class)
internal fun removeTestMain() = Dispatchers.resetMain()
