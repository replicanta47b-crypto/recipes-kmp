package com.example.restapi.di

import com.example.restapi.data.auth.AuthRepositoryImpl
import com.example.restapi.data.network.createHttpClient
import com.example.restapi.data.onboarding.SettingsOnboardingRepository
import com.example.restapi.data.recipes.RecipeRepositoryImpl
import com.example.restapi.domain.recipes.GetRecipeUseCase
import com.example.restapi.domain.favorites.ObserveSavedIdsUseCase
import com.example.restapi.domain.favorites.ObserveSavedRecipesUseCase
import com.example.restapi.domain.favorites.RemoveSavedRecipeUseCase
import com.example.restapi.domain.favorites.ToggleSavedRecipeUseCase
import com.example.restapi.ui.saved.SavedViewModel
import com.example.restapi.domain.recipes.GetRecipeFacetsUseCase
import com.example.restapi.domain.recipes.GetRecipesPageUseCase
import com.example.restapi.domain.recipes.RecipeRepository
import com.example.restapi.ui.recipes.RecipeDetailViewModel
import com.example.restapi.data.security.SecureTokenStorage
import com.example.restapi.domain.auth.AuthRepository
import com.example.restapi.domain.auth.GetCurrentUserUseCase
import com.example.restapi.domain.auth.IsAuthorizedUseCase
import com.example.restapi.domain.auth.LoginUseCase
import com.example.restapi.domain.auth.RegisterUseCase
import com.example.restapi.domain.auth.ValidateEmailUseCase
import com.example.restapi.domain.auth.ValidateNameUseCase
import com.example.restapi.ui.auth.RegisterViewModel
import com.example.restapi.domain.auth.LogoutUseCase
import com.example.restapi.domain.auth.TokenStorage
import com.example.restapi.domain.auth.ValidatePasswordUseCase
import com.example.restapi.domain.auth.ValidateUsernameUseCase
import com.example.restapi.domain.onboarding.CompleteOnboardingUseCase
import com.example.restapi.domain.onboarding.IsOnboardingCompletedUseCase
import com.example.restapi.domain.onboarding.OnboardingRepository
import com.example.restapi.domain.onboarding.ResetOnboardingUseCase
import com.example.restapi.ui.auth.AuthViewModel
import com.example.restapi.ui.home.HomeViewModel
import com.example.restapi.ui.main.MainViewModel
import com.example.restapi.ui.onboarding.OnboardingViewModel
import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

internal val appModule = module {
    // data
    single<Settings> { Settings() }
    singleOf(::SettingsOnboardingRepository) { bind<OnboardingRepository>() }
    singleOf(::SecureTokenStorage) { bind<TokenStorage>() }
    single { createHttpClient(get()) }
    singleOf(::AuthRepositoryImpl) { bind<AuthRepository>() }
    singleOf(::RecipeRepositoryImpl) { bind<RecipeRepository>() }
    // FavoritesRepository comes from the platform module: Room on Android, iOS and desktop, memory on the web.

    // domain
    factoryOf(::IsOnboardingCompletedUseCase)
    factoryOf(::CompleteOnboardingUseCase)
    factoryOf(::ResetOnboardingUseCase)
    factoryOf(::ValidateUsernameUseCase)
    factoryOf(::ValidatePasswordUseCase)
    factoryOf(::LoginUseCase)
    factoryOf(::RegisterUseCase)
    factoryOf(::ValidateEmailUseCase)
    factoryOf(::ValidateNameUseCase)
    factoryOf(::LogoutUseCase)
    factoryOf(::GetCurrentUserUseCase)
    factoryOf(::IsAuthorizedUseCase)
    factoryOf(::GetRecipesPageUseCase)
    factoryOf(::GetRecipeFacetsUseCase)
    factoryOf(::GetRecipeUseCase)
    factoryOf(::ObserveSavedIdsUseCase)
    factoryOf(::ObserveSavedRecipesUseCase)
    factoryOf(::ToggleSavedRecipeUseCase)
    factoryOf(::RemoveSavedRecipeUseCase)

    // presentation
    viewModelOf(::MainViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::AuthViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::RegisterViewModel)
    viewModelOf(::RecipeDetailViewModel)
    viewModelOf(::SavedViewModel)
}
