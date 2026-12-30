# Food Recipes
Welcome to the **Food Recipes** Android application!
This project, developed by
[Sergey Tosunyan](https://www.linkedin.com/in/sergey-tosunyan-543882216/), serves as both as a
personal portfolio and a reference for other developers. The goal is to showcase best practices in
Android development using modern technologies and architectural patterns.

## Overview
**Food Recipes** is an Android app that provides users with various recipes from around the world.
It fetches data from [TheMealDB API](https://www.themealdb.com/api.php), allowing users to explore
recipes by categories, regions, and more.

<p>
  <img width="180" alt="Home" src="./docs/screenshots/home.png"/>
  <img width="180" alt="Search" src="./docs/screenshots/search.png"/>
  <img width="180" alt="Saved Meals" src="./docs/screenshots/saved-meals.png"/>
  <img width="180" alt="Category" src="./docs/screenshots/category.png"/>
  <img width="180" alt="Meal Details" src="./docs/screenshots/meal-details.png"/>
</p>


## Features
* **Daily Special**: Discover a new featured recipe every day
* **Categories**: Browse recipes by various categories
* **Regions**: Explore recipes from different regions
* **Search**: Search recipes by their name
* **Saved Meals**: Save your favorite recipes for quick access later

## Tech Stack
* Kotlin Coroutines, Flows
* MVVM, Multi-module
* Jetpack Compose
* Custom design system
* Voyager
* Retrofit
* Ktor
* Room Database
* Koin
* Local properties
* GitHub Actions

## Getting Started
To set up this project on your local machine, follow these steps:
1. Clone the repository
2. Setup `local.properties` file in the root directory
    ```properties
    KEY_ALIAS=food-recipes
    KEY_PASSWORD=iM3hQqO1s1wUtDqr
    STORE_PASSWORD=iM3hQqO1s1wUtDqr

    MEAL_API_KEY="1"
    MEAL_API_URL="https://www.themealdb.com/api/json/v1"
    ```
3. Create `prod.properties` file in the root directory, with
   [required properties][props]:
4. Sync and run the project

## Roadmap
Planned work, known bugs and the backlog are tracked in
[GitHub Issues](https://github.com/Tosunyan/food-recipes-android/issues) and on the
[project board](https://github.com/users/Tosunyan/projects/1).

## Contributing
See [CONTRIBUTING.md](CONTRIBUTING.md) for what every pull request must contain.

[props]: https://docs.google.com/spreadsheets/d/1MuSYiBYV134sgj6BprrIJxMGM5QlVHRFwMjyO-bLQik/edit
