import random
import subprocess
import os

# Constants
POPULATION_SIZE = 20
GENERATIONS = 50
MUTATION_RATE = 0.1
TOURNAMENT_SIZE = 5

# Define the parameters and their ranges
PARAMETERS = {
    "visited_penalty": (-30, 0),
    "empty_bonus": (0, 1),
    "passable_bonus": (0, 1),
    "wall_penalty": (-20, 0),
    "enemy_paint_penalty": (-10, 10),
    "movement_bonus": (0, 1),
    "enemy_activity_decay": (-20, 0),
    "last_visited_bonus": (0, 10),
    "center_bias_weight": (0, 10),
}



# Random initialization of an individual
def initialize_individual():
    return {param: random.uniform(bounds[0], bounds[1]) for param, bounds in PARAMETERS.items()}

# Evaluate an individual by running a match
# Returns the performance metric (e.g., win rate, score difference, etc.)
def evaluate_individual(individual):
    # Write the individual's parameters to a config file or embed in the ViperX code
    update_viperx_code(individual)

    # Run a match and capture the result
    result = subprocess.run([
        "./gradlew", "run", "-Pmaps=DefaultLarge", "-PteamA=examplefuncsplayer", "-PteamB=ViperX"
    ], stdout=subprocess.PIPE, text=True)

    # Parse the result to extract the performance metric
    score = parse_match_result(result.stdout)
    return score

# Update the ViperX code with new parameters
def update_viperx_code(individual):
    with open("src/ViperX/RobotPlayer.java", "r") as file:
        code = file.read()

    for param, value in individual.items():
        code = code.replace(f"{param} = ", f"{param} = {value:.4f}; // Optimized value")

    with open("src/ViperX/RobotPlayer.java", "w") as file:
        file.write(code)

# Parse match result to extract performance metric
def parse_match_result(output):
    # This assumes the output contains a specific marker for the score
    # Adjust parsing logic based on your match output format
    for line in output.splitlines():
        if "Score:" in line:
            return float(line.split("Score:")[1].strip())
    return 0  # Default if score not found

# Selection: Tournament
def tournament_selection(population, scores):
    selected = random.sample(list(zip(population, scores)), TOURNAMENT_SIZE)
    return max(selected, key=lambda x: x[1])[0]

# Crossover: Single-point
def crossover(parent1, parent2):
    child = {}
    for param in PARAMETERS.keys():
        child[param] = parent1[param] if random.random() < 0.5 else parent2[param]
    return child

# Mutation
def mutate(individual):
    for param, bounds in PARAMETERS.items():
        if random.random() < MUTATION_RATE:
            individual[param] = random.uniform(bounds[0], bounds[1])

# Genetic Algorithm
if __name__ == "__main__":
    # Initialize population
    population = [initialize_individual() for _ in range(POPULATION_SIZE)]

    for generation in range(GENERATIONS):
        print(f"Generation {generation + 1}")

        # Evaluate population
        scores = [evaluate_individual(ind) for ind in population]
        print(f"Best score: {max(scores):.4f}")

        # Create next generation
        new_population = []
        for _ in range(POPULATION_SIZE // 2):
            parent1 = tournament_selection(population, scores)
            parent2 = tournament_selection(population, scores)
            child1 = crossover(parent1, parent2)
            child2 = crossover(parent1, parent2)
            mutate(child1)
            mutate(child2)
            new_population.extend([child1, child2])

        population = new_population

    # Output the best individual
    best_individual = population[scores.index(max(scores))]
    print("Best parameters:")
    for param, value in best_individual.items():
        print(f"{param}: {value:.4f}")
