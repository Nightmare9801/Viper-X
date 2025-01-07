package ViperX.optimizers;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LoopUnroller {
    public static void main(String[] args) {
        File directory = new File("src/main/java/viper/x");

        if (directory.isDirectory()) {
            parse(directory);
        } else {
            System.out.println("The provided path is not a directory.");
        }
    }

    private static void parse(File directory) {
        File[] items = directory.listFiles();

        if (items == null) {
            System.out.println("The directory is empty or an error occurred.");
            return;
        }
        for (File item : items) {
            if (item.isDirectory()) {
                parse(item);
            } else if (item.isFile()) {
                String name = item.getName();
                if(name.endsWith(".java")) {
                    modify(item);
                }
            }
        }
    }

    private static void modify(File file) {
        List<String> lines = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            String regex = "(\\s*)//@Unroll \\(i = (.*?); i < (.*?); i(\\+*?)\\)";
            String regex2 = "(\\s*)//@Unroll \\(i = (.*?); i > (.*?); i(-*?)\\)";
            String regex3 = "(\\s*)//@Unroll \\(i = (.*?); i < (.*?); i \\+= ([0-9]*?)\\)";
            String regex4 = "(\\s*)//@Unroll \\(i = (.*?); i > (.*?); i -= ([0-9]*?)\\)";
            Pattern pattern = Pattern.compile(regex);
            Pattern pattern2 = Pattern.compile(regex2);
            Pattern pattern3 = Pattern.compile(regex3);
            Pattern pattern4 = Pattern.compile(regex4);

            while ((line = br.readLine()) != null) {
                Matcher matcher = pattern.matcher(line);
                Matcher matcher2 = pattern2.matcher(line);
                Matcher matcher3 = pattern3.matcher(line);
                Matcher matcher4 = pattern4.matcher(line);

                if (matcher.matches()) {
                    addFirstLines(lines, line, matcher);

                    unrollLoopNormal(matcher, br, lines); // Process the unroll and add lines to the list
                } else if(matcher2.matches()) {
                    addFirstLines(lines, line, matcher2);

                    unrollLoopNormal(matcher2, br, lines); // Process the unroll and add lines to the list
                } else if(matcher3.matches()) {
                    addFirstLines(lines, line, matcher3);

                    unrollLoopGreedyIncrement(matcher3, br, lines);
                } else if(matcher4.matches()) {
                    addFirstLines(lines, line, matcher4);

                    unrollLoopGreedyDecrement(matcher4, br, lines);
                } else {
                    lines.add(line); // Add non-unroll lines as-is
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Write the modified content back to the file
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file))) {
            for (String outputLine : lines) {
                bw.write(outputLine);
                bw.newLine();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void addFirstLines(List<String> lines, String line, Matcher matcher) {
        lines.add(line + " -> Done"); // Add the //@Unroll line
        lines.add(matcher.group(1) + "/*"); // Add a comment opener
    }

    private static void unrollLoopNormal(Matcher matcher, BufferedReader br, List<String> lines) throws IOException {
        int startValue = Integer.parseInt(matcher.group(2)); // First captured group
        int endCondition = Integer.parseInt(matcher.group(3)); // Second captured group
        String increment = matcher.group(4); // Third captured group

        StringBuilder captured = getUnparsedLoop(matcher, br, lines);

        String loopBody = extractForLoopBodyFromString(captured.toString());

        if (increment.startsWith("++")) {
            for (int i = startValue; i < endCondition; i++) {
                assert loopBody != null;
                String loop = loopBody.replaceAll("\\bi\\b", String.valueOf(i)); // Replace the iterator
                lines.add(matcher.group(1) + loop.replaceAll("\\t+", "")); // Add the unrolled loop body
            }
        } else if(increment.startsWith("--")) {
            for (int i = startValue; i > endCondition; i--) {
                assert loopBody != null;
                String loop = loopBody.replaceAll("\\bi\\b", String.valueOf(i)); // Replace the iterator
                lines.add(matcher.group(1) + loop.replaceAll("\\t+", "")); // Add the unrolled loop body
            }
        }
    }

    private static void unrollLoopGreedyIncrement(Matcher matcher, BufferedReader br, List<String> lines) throws IOException {
        int startValue = Integer.parseInt(matcher.group(2)); // First captured group
        int endCondition = Integer.parseInt(matcher.group(3)); // Second captured group
        int increment = Integer.parseInt(matcher.group(4)); // Third captured group

        StringBuilder captured = getUnparsedLoop(matcher, br, lines);

        String loopBody = extractForLoopBodyFromString(captured.toString());

        for (int i = startValue; i < endCondition; i += increment) {
            assert loopBody != null;
            String loop = loopBody.replaceAll("\\bi\\b", String.valueOf(i)); // Replace the iterator
            lines.add(matcher.group(1) + loop.replaceAll("\\t+", "")); // Add the unrolled loop body
        }
    }

    private static void unrollLoopGreedyDecrement(Matcher matcher, BufferedReader br, List<String> lines) throws IOException {
        int startValue = Integer.parseInt(matcher.group(2)); // First captured group
        int endCondition = Integer.parseInt(matcher.group(3)); // Second captured group
        int increment = Integer.parseInt(matcher.group(4)); // Third captured group

        StringBuilder captured = getUnparsedLoop(matcher, br, lines);

        String loopBody = extractForLoopBodyFromString(captured.toString());

        for (int i = startValue; i > endCondition; i -= increment) {
            assert loopBody != null;
            String loop = loopBody.replaceAll("\\bi\\b", String.valueOf(i)); // Replace the iterator
            lines.add(matcher.group(1) + loop.replaceAll("\\t+", "")); // Add the unrolled loop body
        }
    }

    private static StringBuilder getUnparsedLoop(Matcher matcher, BufferedReader br, List<String> lines) throws IOException {
        String line;
        StringBuilder captured = new StringBuilder();

        // Capture the loop body until //@Close
        while (!(line = br.readLine()).matches("\\s*//@Close")) {
            captured.append(line).append("\n");
        }
        lines.add(captured.toString());
        lines.add(matcher.group(1) + "*/"); // Add a comment closer
        lines.add(matcher.group(1) + "//@Close -> Done");
        return captured;
    }


    /**
     * Extracts the body of the first `for` loop from the given string.
     *
     * @param input The input string containing the code.
     * @return The body of the first `for` loop as a string, or null if no loop is found.
     */
    public static String extractForLoopBodyFromString(String input) {
        // Regex to match the for loop header
        String forLoopRegex = "for\\s*\\(.*?\\)\\s*\\{";
        Pattern pattern = Pattern.compile(forLoopRegex, Pattern.DOTALL);
        Matcher matcher = pattern.matcher(input);

        if (matcher.find()) {
            // Extract the loop body
            return extractForLoopBody(input, matcher.end());
        }
        return null;
    }

    /**
     * Extracts the body of a for loop from the given input string.
     *
     * @param input      The input string.
     * @param startIndex The position where the loop body starts (after the '{').
     * @return The body of the for loop as a string.
     */
    private static String extractForLoopBody(String input, int startIndex) {
        int braceCounter = 1; // Track opening and closing braces
        int currentIndex = startIndex;

        while (braceCounter > 0 && currentIndex < input.length()) {
            char c = input.charAt(currentIndex);
            if (c == '{') {
                braceCounter++;
            } else if (c == '}') {
                braceCounter--;
            }
            currentIndex++;
        }

        // Return the loop body
        return input.substring(startIndex, currentIndex - 1).trim();
    }
}