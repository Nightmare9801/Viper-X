import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class GeneticAlgorithm {

    // Constants
    private static final int POPULATION_SIZE = 4;
    private static final int GENERATIONS = 10;
    private static final double MUTATION_RATE = 0.1;
    private static final int TOURNAMENT_SIZE = 5;
    private static final String VIPERX_SRC_PATH = "F:/Battlecode/java/src/ViperX/RobotPlayer.java";  // Path to original RobotPlayer.java

    private static final List<String> PARAMETERS = Arrays.asList(
            "enemyActivityFactor", "enemyDecayFactor", "enemyTileCanMove", "wall", "canMoveFactor",
            "lastVisitedFactor", "centerBiasFactor", "visitedFactor"
    );

    // Random initialization of an individual
    public static List<Map<String, Double>> initializePopulation(int size) {
        List<Map<String, Double>> population = new ArrayList<>();
        Random rand = new Random();
        for (int i = 0; i < size; i++) {
            Map<String, Double> individual = new HashMap<>();
            for (String param : PARAMETERS) {
                individual.put(param, 0.1 + (100 - 0.1) * rand.nextDouble());  // Initialize with random values
            }
            population.add(individual);
        }
        return population;
    }

    // Evaluate an individual by running a match against another individual
    public static int evaluateIndividual(Map<String, Double> individual, int individualId, Map<String, Double> opponentIndividual, int opponentId) throws IOException, InterruptedException {
        // Create directories for both individuals
        String individualDir = "F:/Battlecode/java/src/indi" + individualId;
        String opponentDir = "F:/Battlecode/java/src/indi" + opponentId;

        // Create directories
        Files.createDirectories(Paths.get(individualDir));
        Files.createDirectories(Paths.get(opponentDir));

        // Copy the original RobotPlayer.java to both directories
        Files.copy(Paths.get(VIPERX_SRC_PATH), Paths.get(individualDir, "RobotPlayer.java"), StandardCopyOption.REPLACE_EXISTING);
        Files.copy(Paths.get(VIPERX_SRC_PATH), Paths.get(opponentDir, "RobotPlayer.java"), StandardCopyOption.REPLACE_EXISTING);

        // Write the individual's parameters to the copied ViperX code in the individual directory
        updateViperxCode(individual, individualDir);
        updateViperxCode(opponentIndividual, opponentDir);

        // Run a match between the two individuals
        int score = 0;
        String[] maps = {"DefaultLarge", "DefaultSmall", "DefaultMedium"};
        for (String map : maps) {
            ProcessBuilder processBuilder = new ProcessBuilder(
                    "F:\\Battlecode\\java\\gradlew.bat", "run", "-Pmaps=" + map,
                    "-PteamA=" + individualDir.substring(23),
                    "-PteamB=" + opponentDir.substring(23));

            // Set the working directory where gradlew.bat is located
            processBuilder.directory(new File("F:\\Battlecode\\java\\"));

            // Merge stdout and stderr
            processBuilder.redirectErrorStream(true);

            try {
                Process process = processBuilder.start();

                // Capture output
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                StringBuilder output = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }

                int exitCode = process.waitFor();
                System.out.println("Process exited with code: " + exitCode);
                System.out.println("Process output:\n" + output);

                // Parse the result to extract the performance metric
                score += parseMatchResult(output.toString(), individualDir.substring(4));
            } catch (IOException | InterruptedException e) {
                e.printStackTrace();
            }
        }

        // Clean up by deleting the individual directories after the match
        Files.walk(Paths.get(individualDir))
                .sorted(Comparator.reverseOrder())
                .map(Path::toFile)
                .forEach(File::delete);

        Files.walk(Paths.get(opponentDir))
                .sorted(Comparator.reverseOrder())
                .map(Path::toFile)
                .forEach(File::delete);

        System.out.println(score);

        return score;
    }

    // Update the ViperX code with new parameters for an individual in a given directory
    public static void updateViperxCode(Map<String, Double> individual, String individualDir) throws IOException {
        Path filePath = null;
        String code = null;
        boolean k = false;
        while(!k){
            try {
                filePath = Paths.get(individualDir, "RobotPlayer.java");
                code = Files.readString(filePath);
                k = true;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // Replace the parameters with the individual's optimized values
        for (Map.Entry<String, Double> entry : individual.entrySet()) {
            String param = entry.getKey();
            Double value = entry.getValue();
            code = code.replace("ViperX", individualDir.substring(23)); // Replace team name
            code = code.replace(param + " = ", param + " = " + String.format("%.4f", value) + "; // Optimized value");
        }

        Files.writeString(filePath, code);
    }

    // Parse match result to extract performance metric (win or score)
    public static int parseMatchResult(String logOutput, String id) {
        Pattern winnerPattern = Pattern.compile("\\[server\\] (.*?) \\(.*?\\) wins");
        Matcher matcher = winnerPattern.matcher(logOutput);

        if (matcher.find()) {
            String winner = matcher.group(1).trim();
            if (winner.equals(id)) {
                return 1;  // Win
            } else {
                return 0;  // Loss
            }
        }
        return -1;  // Default if match result is not found
    }

    // Selection: Tournament
    public static Map<String, Double> tournamentSelection(List<Map<String, Double>> population, List<Integer> scores) {
        Random rand = new Random();
        List<Map.Entry<Map<String, Double>, Integer>> selected = new ArrayList<>();
        for (int i = 0; i < TOURNAMENT_SIZE; i++) {
            int index = rand.nextInt(population.size());
            selected.add(new AbstractMap.SimpleEntry<>(population.get(index), scores.get(index)));
        }
        return selected.stream().max(Comparator.comparingInt(Map.Entry::getValue)).get().getKey();
    }

    // Crossover: Single-point
    public static Map<String, Double> crossover(Map<String, Double> parent1, Map<String, Double> parent2) {
        Map<String, Double> child = new HashMap<>();
        Random rand = new Random();
        for (String param : PARAMETERS) {
            child.put(param, rand.nextDouble() < 0.5 ? parent1.get(param) : parent2.get(param));
        }
        return child;
    }

    // Mutation
    public static void mutate(Map<String, Double> individual) {
        Random rand = new Random();
        for (String param : PARAMETERS) {
            if (rand.nextDouble() < MUTATION_RATE) {
                individual.put(param, 0.1 + (100 - 0.1) * rand.nextDouble());  // Mutate within a reasonable range
            }
        }
    }

    public static void main(String[] args) throws IOException, InterruptedException {
        List<Map<String, Double>> population = initializePopulation(POPULATION_SIZE);

        // Track the best score
        int bestScore = -1;
        Map<String, Double> bestIndividual = null;

        for (int generation = 0; generation < GENERATIONS; generation++) {
            System.out.println("Generation " + (generation + 1));

            // Evaluate population
            List<Integer> scores = new ArrayList<>();
            for (int i = 0; i < population.size(); i++) {
                // Randomly select an opponent from the population
                int opponentId = new Random().nextInt(POPULATION_SIZE);
                while (opponentId == i) {
                    opponentId = new Random().nextInt(POPULATION_SIZE);  // Ensure opponent is different
                }
                Map<String, Double> opponentIndividual = population.get(opponentId);

                int score = evaluateIndividual(population.get(i), i + 1, opponentIndividual, opponentId + 1);
                scores.add(score);
            }

            // Find the best score of the generation
            int maxScore = Collections.max(scores);
            if (maxScore > bestScore) {
                bestScore = maxScore;
                bestIndividual = population.get(scores.indexOf(maxScore));
            }

            System.out.println("Best score: " + bestScore);

            // Sort population by score in descending order and select the top half
            List<Map.Entry<Map<String, Double>, Integer>> sortedPopulationWithScores = new ArrayList<>();
            for (int i = 0; i < population.size(); i++) {
                sortedPopulationWithScores.add(new AbstractMap.SimpleEntry<>(population.get(i), scores.get(i)));
            }
            sortedPopulationWithScores.sort((a, b) -> b.getValue() - a.getValue());

            List<Map<String, Double>> bestIndividuals = new ArrayList<>();
            for (int i = 0; i < POPULATION_SIZE / 2; i++) {
                bestIndividuals.add(sortedPopulationWithScores.get(i).getKey());
            }

            // Create next generation with best individuals + new individuals from crossover and mutation
            List<Map<String, Double>> newPopulation = new ArrayList<>(bestIndividuals);
            for (int i = 0; i < POPULATION_SIZE / 2; i++) {
                Map<String, Double> parent1 = tournamentSelection(population, scores);
                Map<String, Double> parent2 = tournamentSelection(population, scores);
                Map<String, Double> child1 = crossover(parent1, parent2);
                Map<String, Double> child2 = crossover(parent1, parent2);
                mutate(child1);
                mutate(child2);
                newPopulation.add(child1);
                newPopulation.add(child2);
            }

            population = newPopulation;
        }

        // Output the best individual
        System.out.println("Best parameters:");
        for (Map.Entry<String, Double> entry : bestIndividual.entrySet()) {
            System.out.println(entry.getKey() + ": " + String.format("%.4f", entry.getValue()));
        }
    }
}
