import random
import subprocess
import os
import re
import shutil

# Constants
POPULATION_SIZE = 4
GENERATIONS = 10
MUTATION_RATE = 0.1
TOURNAMENT_SIZE = 5
VIPERX_SRC_PATH = "F:\Battlecode\java\src\ViperX\RobotPlayer.java"  # Path to original RobotPlayer.java

# Define the parameters and their ranges
PARAMETERS = [
    "enemyActivityFactor",
    "enemyDecayFactor",
    "enemyTileCanMove",
    "wall",
    "canMoveFactor",
    "lastVisitedFactor",
    "centerBiasFactor",
    "visitedFactor"
]

# Random initialization of an individual
def initialize_population(x):
    population = []
    for _ in range(x):
        individual = {
            param: random.uniform(0.1, 100) for param in PARAMETERS
        }
        population.append(individual)
    return population

# Evaluate an individual by running a match against another individual
# Returns the performance metric (e.g., win rate, score difference, etc.)
def evaluate_individual(individual, individual_id, opponent_individual, opponent_id):
    # Create directories for both individuals
    individual_dir = f"src/indi{individual_id}"
    opponent_dir = f"src/indi{opponent_id}"

    os.makedirs(individual_dir, exist_ok=True)
    os.makedirs(opponent_dir, exist_ok=True)

    # Copy the original RobotPlayer.java to both directories
    shutil.copy(VIPERX_SRC_PATH, os.path.join(individual_dir, "RobotPlayer.java"))
    shutil.copy(VIPERX_SRC_PATH, os.path.join(opponent_dir, "RobotPlayer.java"))

    # Write the individual's parameters to the copied ViperX code in the individual directory
    update_viperx_code(individual, individual_dir)
    update_viperx_code(opponent_individual, opponent_dir)


    # Run a match between the two individuals
    result = subprocess.run([
        ".\gradlew.bat", "run", "-Pmaps=DefaultLarge", 
        f"-PteamA={individual_dir[4:]}", 
        f"-PteamB={opponent_dir[4:]}"
    ], stdout=subprocess.PIPE, text=True)

    # Parse the result to extract the performance metric
    score = parse_match_result(result.stdout, individual_dir[4:])

    result = subprocess.run([
        ".\gradlew.bat", "run", "-Pmaps=DefaultSmall", 
        f"-PteamA={individual_dir[4:]}", 
        f"-PteamB={opponent_dir[4:]}"
    ], stdout=subprocess.PIPE, text=True)

    # Parse the result to extract the performance metric
    score += parse_match_result(result.stdout, individual_dir[4:])

    result = subprocess.run([
        ".\gradlew.bat", "run", "-Pmaps=DefaultMedium", 
        f"-PteamA={individual_dir[4:]}", 
        f"-PteamB={opponent_dir[4:]}"
    ], stdout=subprocess.PIPE, text=True)

    score += parse_match_result(result.stdout, individual_dir[4:])

    print(score)

    # Clean up by deleting the individual directories after the match
    shutil.rmtree(individual_dir)
    shutil.rmtree(opponent_dir)

    return score

# Update the ViperX code with new parameters for an individual in a given directory
def update_viperx_code(individual, individual_dir):
    with open(os.path.join(individual_dir, "RobotPlayer.java"), "r") as file:
        code = file.read()

    # Replace the parameters with the individual's optimized values
    for param, value in individual.items():
        code = code.replace("ViperX", individual_dir[4:])
        code = code.replace(f"{param} = ", f"{param} = {value:.4f}; // Optimized value")

    with open(os.path.join(individual_dir, "RobotPlayer.java"), "w") as file:
        file.write(code)

# Parse match result to extract performance metric (win or score)
def parse_match_result(log_output, id):
    winner_pattern = r"\[server\] (.*?) \(.*?\) wins"
    match = re.search(winner_pattern, log_output)
    
    if match:
        winner = match.group(1)
        if winner.strip() == id:
            return 1  # Win
        else:
            return 0  # Loss
    return -1  # Default if match result is not found

# Selection: Tournament
def tournament_selection(population, scores):
    selected = random.sample(list(zip(population, scores)), TOURNAMENT_SIZE)
    return max(selected, key=lambda x: x[1])[0]

# Crossover: Single-point
def crossover(parent1, parent2):
    child = {}
    for param in PARAMETERS:
        child[param] = parent1[param] if random.random() < 0.5 else parent2[param]
    return child

# Mutation
def mutate(individual):
    for param in PARAMETERS:
        if random.random() < MUTATION_RATE:
            individual[param] = random.uniform(0.1, 100)  # Mutate within a reasonable range

# Genetic Algorithm
if __name__ == "__main__":
    # Initialize population
    population = initialize_population(POPULATION_SIZE)

    # Track the best score
    best_score = -1
    best_individual = None

    for generation in range(GENERATIONS):
        print(f"Generation {generation + 1}")

        # Evaluate population
        scores = []
        for i, ind in enumerate(population):
            # Randomly select an opponent from the population
            opponent_id = random.choice([j for j in range(POPULATION_SIZE) if j != i])
            opponent_individual = population[opponent_id]

            score = evaluate_individual(ind, i+1, opponent_individual, opponent_id+1)
            scores.append(score)
        
        # Find the best score of the generation
        max_score = max(scores)
        if max_score > best_score:
            best_score = max_score
            best_individual = population[scores.index(max_score)]

        print(f"Best score: {best_score:.4f}")

        # Sort population by score in descending order and select the top half
        sorted_population_with_scores = sorted(zip(population, scores), key=lambda x: x[1], reverse=True)
        best_individuals = [individual for individual, _ in sorted_population_with_scores[:POPULATION_SIZE // 2]]

        # Create next generation with best individuals + new individuals from crossover and mutation
        new_population = best_individuals.copy()  # Start with the best individuals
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
    print("Best parameters:")
    for param, value in best_individual.items():
        print(f"{param}: {value:.4f}")
