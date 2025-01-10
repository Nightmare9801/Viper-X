import random
import subprocess
import os
import re
import shutil
import numpy as np
from skopt import Optimizer
from skopt.space import Real
from skopt.utils import use_named_args

# Constants
POPULATION_SIZE = 5
GENERATIONS = 50
MUTATION_RATE = 0.1
VIPERX_SRC_PATH = "F:/Battlecode/java/src/examplefuncsplayer/RobotPlayer.java"  # Path to original RobotPlayer.java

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

# Bounds for each parameter (to guide the optimization)
param_space = [
    Real(0.1, 100.0, name=param) for param in PARAMETERS
]

# Initialize the Bayesian optimizer
optimizer = Optimizer(param_space, base_estimator="GP", acq_optimizer="auto", n_initial_points=5)

# Random initialization of an individual
def initialize_population():
    population = []
    for _ in range(POPULATION_SIZE):
        individual = {
            param: random.uniform(0.1, 100) for param in PARAMETERS
        }
        population.append(individual)
    return population

# Evaluate an individual by running a match against another individual
def evaluate_individual(individual, individual_id, opponent_individual, opponent_id):
    individual_dir = f"src/indi{individual_id}"
    opponent_dir = f"src/indi{opponent_id}"

    os.makedirs(individual_dir, exist_ok=True)
    os.makedirs(opponent_dir, exist_ok=True)

    shutil.copy(VIPERX_SRC_PATH, os.path.join(individual_dir, "RobotPlayer.java"))
    shutil.copy(VIPERX_SRC_PATH, os.path.join(opponent_dir, "RobotPlayer.java"))

    update_viperx_code(individual, individual_dir)
    update_viperx_code(opponent_individual, opponent_dir)

    result = subprocess.run([
        ".\\gradlew.bat", "run", "-Pmaps=DefaultLarge",
        f"-PteamA={individual_dir[4:]}",
        f"-PteamB={opponent_dir[4:]}"
    ], stdout=subprocess.PIPE, text=True)

    score = parse_match_result(result.stdout, individual_dir[4:])

    shutil.rmtree(individual_dir)
    shutil.rmtree(opponent_dir)

    return score

def update_viperx_code(individual, individual_dir):
    with open(os.path.join(individual_dir, "RobotPlayer.java"), "r") as file:
        code = file.read()

    for param, value in individual.items():
        code = code.replace("ViperX", individual_dir[4:])
        code = code.replace(f"{param} = ", f"{param} = {value:.4f}; // Optimized value")

    with open(os.path.join(individual_dir, "RobotPlayer.java"), "w") as file:
        file.write(code)

def parse_match_result(log_output, id):
    winner_pattern = r"\[server\] (.*?) \(.*?\) wins"
    match = re.search(winner_pattern, log_output)

    if match:
        winner = match.group(1)
        if winner.strip() == id:
            return 1
        else:
            return 0
    return -1

# Function to optimize using Bayesian Optimization
@use_named_args(param_space)
def objective(**params):
    # The objective function to minimize (or maximize)
    print(f"Evaluating with params: {params}")
    
    # Convert the params to a dictionary
    individual = {param: params[param] for param in PARAMETERS}
    
    # Randomly select an opponent
    opponent_id = random.randint(0, POPULATION_SIZE - 1)
    opponent_individual = population[opponent_id]
    
    # Call the function that evaluates an individual
    score = evaluate_individual(individual, 0, opponent_individual, opponent_id)
    
    # We want to maximize the score, so we negate it for minimization.
    return -score  # Ensure this is a scalar (single number)

# Initialize population
population = initialize_population()

# Optimize with Bayesian Optimization
for generation in range(GENERATIONS):
    print(f"Generation {generation + 1}")

    # Run optimization to find the best parameters
    optimizer.tell(optimizer.ask(), objective)  # Ask and Tell mechanism
    best_params = optimizer.Xi[np.argmin(optimizer.yi)]  # Extract the best parameters

    print(f"Best params at generation {generation + 1}: {best_params}")
    print(f"Best score: {-min(optimizer.yi)}")

# The optimizer has been running and updating its best parameters based on the score.

# Best individual from optimization
best_individual = dict(zip(PARAMETERS, best_params))
print("Final best parameters:")
for param, value in best_individual.items():
    print(f"{param}: {value:.4f}")
