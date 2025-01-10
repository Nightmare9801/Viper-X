package ViperX;

import battlecode.common.*;

import java.util.*;


/**
 * RobotPlayer is the class that describes your main robot strategy.
 * The run() method inside this class is like your main function: this is what we'll call once your robot
 * is created!
 */
public class RobotPlayer {
    /**
     * We will use this variable to count the number of turns this robot has been alive.
     * You can use static variables like this to save any information you want. Keep in mind that even though
     * these variables are static, in Battlecode they aren't actually shared between your robots.
     */
    static int turnCount = 0;

    /**
     * A random number generator.
     * We will use this RNG to make some random moves. The Random class is provided by the java.util.Random
     * import at the top of this file. Here, we *seed* the RNG with a constant number (6147); this makes sure
     * we get the same sequence of numbers every time this code is run. This is very useful for debugging!
     */
    static final Random rng = new Random(6147);

    /** Array containing all the possible movement directions. */
    static final Direction[] directions = {
            Direction.NORTH,
            Direction.NORTHEAST,
            Direction.EAST,
            Direction.SOUTHEAST,
            Direction.SOUTH,
            Direction.SOUTHWEST,
            Direction.WEST,
            Direction.NORTHWEST,
    };


    static int numSoldier = 0;
    static int numMopper = 0;
    static int numSplasher = 0;
    int numTowers = 0;

    static double probabilityValue = 0.5;

    static boolean[][] visited = null;

    static double[][] enemyActivity = null;

    static short[][] map = null;

    static Direction lastVisited = null;

    static MapLocation destination;

    static int middleX = 0;
    static int middleY = 0;

    /**
     * run() is the method that is called when a robot is instantiated in the Battlecode world.
     * It is like the main function for your robot. If this method returns, the robot dies!
     *
     * @param rc  The RobotController object. You use it to perform actions from this robot, and to get
     *            information on its current status. Essentially your portal to interacting with the world.
     **/
    public static void run(RobotController rc) throws GameActionException {
        //Clock.yield();
        if (visited == null) {
            visited = new boolean[rc.getMapWidth() + 1][rc.getMapHeight() + 1];
            map = new short[rc.getMapWidth() + 1][rc.getMapHeight() + 1];
            enemyActivity = new double[rc.getMapWidth() + 1][rc.getMapHeight() + 1];
            middleX = visited.length >> 1;
            middleY = visited[0].length >> 1;
        }
        // Hello world! Standard output is very useful for debugging.
        // Everything you say here will be directly viewable in your terminal when you run a match!
        //System.out.println("I'm alive");

        // You can also use indicators to save debug notes in replays.
        rc.setIndicatorString("Hello world!");

        while (true) {
            // This code runs during the entire lifespan of the robot, which is why it is in an infinite
            // loop. If we ever leave this loop and return from run(), the robot dies! At the end of the
            // loop, we call Clock.yield(), signifying that we've done everything we want to do.

            turnCount += 1;  // We have now been alive for one more turn!

            // Try/catch blocks stop unhandled exceptions, which cause your robot to explode.
            try {
                // The same run() function is called for every robot on your team, even if they are
                // different types. Here, we separate the control depending on the UnitType, so we can
                // use different strategies on different robots. If you wish, you are free to rewrite
                // this into a different control structure!
                switch (rc.getType()){
                    case SOLDIER: runSoldier(rc); break;
                    case MOPPER: runMopper(rc); break;
                    case SPLASHER: runSplashers(rc); break;
                    default: runTower(rc); break;
                }
            }
            catch (GameActionException e) {
                // Oh no! It looks like we did something illegal in the Battlecode world. You should
                // handle GameActionExceptions judiciously, in case unexpected events occur in the game
                // world. Remember, uncaught exceptions cause your robot to explode!
                System.out.println("GameActionException");
                e.printStackTrace();

            } catch (Exception e) {
                // Oh no! It looks like our code tried to do something bad. This isn't a
                // GameActionException, so it's more likely to be a bug in our code.
                System.out.println("Exception");
                e.printStackTrace();

            } finally {
                // Signify we've done everything we want to do, thereby ending our turn.
                // This will make our code wait until the next turn, and then perform this loop again.
                Clock.yield();
            }
            // End of loop: go back to the top. Clock.yield() has ended, so it's time for another turn!
        }

        // Your code should never reach here (unless it's intentional)! Self-destruction imminent...
    }

    /**
     * Run a single turn for towers.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runTower(RobotController rc) throws GameActionException{
        // Pick a direction to build in.
        Direction dir = directions[rng.nextInt(directions.length)];
        MapLocation nextLoc = rc.getLocation().add(dir);

        int totalUnits = numSoldier + numMopper + numSplasher;

        if(rc.canUpgradeTower(rc.getLocation()) && totalUnits % 10 == 0 && totalUnits != 0) {
            rc.upgradeTower(rc.getLocation());
            System.out.println("Upgraded !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!" + rc.getID());
        } else {// Determine the next unit type based on the ratio
            if (totalUnits % 6 < 3) { // 3 out of 6 should be Soldiers
                if (rc.canBuildRobot(UnitType.SOLDIER, nextLoc)) {
                    rc.buildRobot(UnitType.SOLDIER, nextLoc);
                    //System.out.println("BUILT A SOLDIER");
                    numSoldier++;
                } else if (rc.canBuildRobot(UnitType.SPLASHER, nextLoc)) {
                    rc.buildRobot(UnitType.SPLASHER, nextLoc);
                    //System.out.println("BUILT A SPLASHER");
                    numSplasher++;
                }
            } else if (totalUnits % 6 < 5) { // 2 out of 6 should be Splashers
                if (rc.canBuildRobot(UnitType.SPLASHER, nextLoc)) {
                    rc.buildRobot(UnitType.SPLASHER, nextLoc);
                    //System.out.println("BUILT A SPLASHER");
                    numSplasher++;
                }
            } else { // 1 out of 7 should be Moppers
                if (rc.canBuildRobot(UnitType.MOPPER, nextLoc)) {
                    rc.buildRobot(UnitType.MOPPER, nextLoc);
                    //System.out.println("BUILT A MOPPER");
                    numMopper++;
                }
            }
        }

        // Read incoming messages
        Message[] messages = rc.readMessages(-1);
        for (Message m : messages) {
            int msg = m.getBytes();
            if((msg & 1) == 1){
                RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
                for (RobotInfo ally : allyRobots) {
                    if (rc.canSendMessage(ally.location, msg)) {
                        rc.sendMessage(ally.location, msg);
                    }
                }
            } else if ((msg & 0b10) == 0b10)  {

                MapLocation loc = new MapLocation(msg >> 20, msg >> 8);
                if (rc.onTheMap(loc) && rc.canTransferPaint(loc, rc.getPaint() >> 1)) {
                    rc.transferPaint(loc, rc.getPaint() >> 1);
                    System.out.println("Successfully transferred paint.");
                }
            }
        }

        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if(enemyRobots.length != 0) {
            for(int i = 0; i < enemyRobots.length; i++){
                MapLocation loc = enemyRobots[i].getLocation();
                if (rc.canAttack(loc)) {
                    rc.attack(loc);
                    break;
                }
            }
        }
    }


    /**
     * Run a single turn for a Soldier.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */

    public static void runSoldier(RobotController rc) throws GameActionException {
        MapLocation currentLocation = rc.getLocation();
        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();
        MapInfo curRuin = null;

        // Search for a nearby ruin that does not already have a tower built
        for (MapInfo tile : nearbyTiles) {
            if (tile.hasRuin()) {
                MapLocation ruinLoc = tile.getMapLocation();
                boolean towerNearby = rc.senseNearbyRobots(ruinLoc, 1, rc.getTeam()).length > 0;

                // Check if there is a completed tower near the ruin

                if (!towerNearby) {
                    curRuin = tile;
                    break;
                }
            }
        }

        if (curRuin != null) {
            MapLocation targetLoc = curRuin.getMapLocation();
            Direction dir = currentLocation.directionTo(targetLoc);

            // Move towards the ruin
            if (rc.canMove(dir)) {
                rc.move(dir);
            }

            // Dynamically determine the type of tower to build based on the ratio
            UnitType towerType = getTowerType(rc);

            // Mark the tower pattern if not already marked
            MapLocation shouldBeMarked = curRuin.getMapLocation().subtract(dir);
            if (rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY
                    && rc.canMarkTowerPattern(towerType, targetLoc)) {
                rc.markTowerPattern(towerType, targetLoc);
                System.out.println("Trying to build a " + towerType.name() + " at " + targetLoc);
            }

            // Fill in any spots in the pattern with the appropriate paint
            for (MapInfo patternTile : rc.senseNearbyMapInfos(targetLoc, 8)) {
                if (patternTile.getMark() != patternTile.getPaint() && patternTile.getMark() != PaintType.EMPTY) {
                    boolean useSecondaryColor = patternTile.getMark() == PaintType.ALLY_SECONDARY;
                    if (rc.canAttack(patternTile.getMapLocation())) {
                        rc.attack(patternTile.getMapLocation(), useSecondaryColor);
                    }
                }
            }

            // Complete the tower if the pattern is ready
            if (rc.canCompleteTowerPattern(towerType, targetLoc)) {
                rc.completeTowerPattern(towerType, targetLoc);
                rc.setTimelineMarker("Built a " + towerType.name(), 0, 255, 0);
            }
        }

        // Move and attack randomly if no ruin is available
        Direction dir = directions[rng.nextInt(directions.length)];
        MapLocation nextLoc = currentLocation.add(dir);
        if (rc.canMove(dir)) {
            rc.move(dir);
        }

        // Try to paint beneath us as we walk to avoid paint penalties
        // Avoid wasting paint by re-painting ally tiles
        MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
        if (!currentTile.getPaint().isAlly() && rc.canAttack(rc.getLocation())) {
            rc.attack(rc.getLocation());
        }
    }

    /**
     * Determines the tower type to build based on the desired 3:2:1 ratio.
     */
    private static UnitType getTowerType(RobotController rc) {
        int totalTowers = rc.getNumberTowers();

        // Determine the next tower type based on the ratio
        if (totalTowers % 6 < 3 ) {
            return UnitType.LEVEL_ONE_MONEY_TOWER;
        } else if (totalTowers % 6 < 5) {
            return UnitType.LEVEL_ONE_DEFENSE_TOWER;
        } else {
            return UnitType.LEVEL_ONE_PAINT_TOWER;
        }
    }




    public static void runSplashers(RobotController rc) throws GameActionException {
        // Attack logic
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if (enemyRobots.length != 0) {
            int bestI = -1;
            int bestScore = Integer.MIN_VALUE;

            for (int i = 0; i < enemyRobots.length; i++) {
                MapLocation loc = enemyRobots[i].getLocation();
                int score = rc.canAttack(loc) ? (rc.senseMapInfo(loc).hasRuin() ? 10 : 1) : -10;

                if (score > bestScore) {
                    bestI = i;
                    bestScore = score;
                }
            }

            MapLocation desiredLoc = enemyRobots[bestI].getLocation();
            if (rc.canAttack(desiredLoc)) {
                rc.attack(desiredLoc);
                //break; // Skip movement if an attack is made
            }
        } else {
            // Attack neutral or enemy tiles if no enemies are nearby
            for (Direction dir : directions) {
                MapLocation loc = rc.getLocation().add(dir);
                if (rc.canAttack(loc) && !rc.senseMapInfo(loc).getPaint().isAlly()) {
                    rc.attack(loc);
                    break; // Skip movement if an attack is made
                }
            }
        }

        // Paint collection and signaling
        if (rc.getPaint() < 150) {
            RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
            int message = (rc.getLocation().x << 20) | (rc.getLocation().y << 8) | 0b10;
            for (RobotInfo ally : allyRobots) {
                if (rc.canSendMessage(ally.getLocation(), message)) {
                    rc.sendMessage(ally.getLocation(), message);
                }
            }
        }

        // Movement logic
        short[] probabilities = new short[8];
        MapLocation currentLocation = rc.getLocation();
        boolean canAttack = rc.getPaint() >= 50;

        for (MapInfo tile : rc.senseNearbyMapInfos()) {
            MapLocation loc = tile.getMapLocation();
            Direction dir = currentLocation.directionTo(loc);
            int di = getDirectionIndex(dir);
            if (di < 0) continue;

            PaintType type = tile.getPaint();
            if (type == PaintType.EMPTY || type == PaintType.ENEMY_PRIMARY || type == PaintType.ENEMY_SECONDARY) {
                probabilities[di] += 4;
            } else if (type == PaintType.ALLY_PRIMARY || type == PaintType.ALLY_SECONDARY) {
                probabilities[di] += 2;
            } else {
                probabilities[di] -= 2;
            }

            // Ruin prioritization
            RobotInfo info = rc.senseRobotAtLocation(loc);
            if (tile.hasRuin() && info != null && info.getTeam().equals(rc.getTeam().opponent())) {
                probabilities[di] += 15000;
            } else if(tile.hasRuin() && info != null && info.getTeam().equals(rc.getTeam())) {
                probabilities[di] -= 1000;
            } else if(tile.hasRuin()) {
                probabilities[di] -= 500;
            }
        }

        // Adjust probabilities based on paint reserves
        /*if (!canAttack) {
            for (int i = 0; i < 8; i++) {
                if (probabilities[i] > 0) {
                    MapLocation loc = currentLocation.add(directions[i]);
                    PaintType type = rc.senseMapInfo(loc).getPaint();
                    if (type == PaintType.ALLY_PRIMARY || type == PaintType.ALLY_SECONDARY) {
                        probabilities[i] += 10;
                    } else if (type == PaintType.ENEMY_PRIMARY || type == PaintType.ENEMY_SECONDARY) {
                        probabilities[i] -= 3;
                    }
                }
            }
        }*/

        /*for(int i = 0; i < 8; i++) {
            if(rc.senseMapInfo(rc.getLocation().add(directions[i])).isWall()) {
                probabilities[i] -= 1000;
            } else {
                probabilities[i] += 1000;
            }
        }*/

        // Find the best movement direction and avoid staying in the same area
        int bestI = 0;
        for (int i = 1; i < 8; i++) {
            if (probabilities[i] > probabilities[bestI]) {
                bestI = i;
            }
        }

        Direction desiredDir = directions[bestI];
        MapLocation newLocation = currentLocation.add(desiredDir);
        if (rc.canMove(desiredDir) && !visited[newLocation.x][newLocation.y]) {
            rc.move(desiredDir);
            visited[newLocation.x][newLocation.y] = true; // Mark the location as visited
        }
    }


    /**
     * Bug navigation logic to reach a target while avoiding obstacles.
     * @param start Starting location.
     * @param target Target location.
     * @return Direction to move towards the target.
     */
    private static Direction bugNavigate(MapLocation start, MapLocation target, RobotController rc) throws GameActionException {
        Direction dirToTarget = start.directionTo(target);

        if (rc.canMove(dirToTarget)) {
            // If directly movable towards target, move in that direction
            return dirToTarget;
        }

        // Bug mode: Circumnavigate obstacles
        for (Direction dir : directions) {
            MapLocation neighbor = start.add(dir);
            if (rc.canMove(dir) && rc.onTheMap(neighbor)) {
                return dir; // Move along the obstacle boundary
            }
        }

        // No valid move found, return null
        return null;
    }


    /**
     * Run a single turn for a Mopper.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runMopper(RobotController rc) throws GameActionException {
        double enemyActivityFactor = 100;
        double enemyDecayFactor = 28;
        double wallPenalty = -10.0;
        double canMoveFactor = 10.0;
        double lastVisitedFactor = 22.5;
        double centerBiasFactor = 15.0;
        double visitedPenalty = -25.0;
        double visitedFactor = 25.0;

        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();
        double[] probabilities = new double[8];
        boolean moved = false;

        // Process incoming messages to update enemy activity
        for (Message m : rc.readMessages(-1)) {
            int msg = m.getBytes();
            if ((msg & 1) == 1) {
                int x = msg >> 20;
                int y = msg >> 8;
                //enemyActivity[x][y] += enemyActivityFactor / 2;
            }
        }

        // Compute probabilities for each direction
        for (MapInfo tile : nearbyTiles) {
            MapLocation loc = tile.getMapLocation();
            Direction dir = rc.getLocation().directionTo(loc);
            int dirIndex = getDirectionIndex(dir);

            if (dirIndex < 0) continue; // Skip invalid directions

            double probability = 0;
            boolean canMove = rc.canMove(dir);

            // Adjust for enemy paint
            PaintType type = tile.getPaint();
            if (type == PaintType.ENEMY_PRIMARY || type == PaintType.ENEMY_SECONDARY) {
                if (rc.canAttack(loc)) {
                    rc.attack(loc);
                }
                enemyActivity[loc.x][loc.y] += enemyActivityFactor;
                if (canMove) probability += canMoveFactor;

                // Broadcast enemy location to nearby allies
                int cords = (loc.x << 20) | (loc.y << 8) | 1;
                RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
                for (RobotInfo ally : allyRobots) {
                    try {
                        if (ally != null && ally.location != null && rc.canSendMessage(ally.location, cords)) {
                            rc.sendMessage(ally.location, cords);
                        }
                    } catch (NullPointerException e) {
                        System.out.println("Oops! Wrong person.");
                    }
                }
            }

            // Adjust for visited status
            probability += visited[loc.x][loc.y] ? visitedPenalty : visitedFactor;

            // Adjust for tile features
            if (tile.isWall()) {
                probability += wallPenalty;
            } else if (tile.isPassable() && canMove) {
                probability += canMoveFactor;
            }

            // Adjust for enemy activity
            double enemyActivityLevel = enemyActivity[loc.x][loc.y];
            if (enemyActivityLevel > 0) {
                enemyActivity[loc.x][loc.y] -= enemyDecayFactor;
                probability += enemyActivityLevel;
            }

            // Last visited direction bonus
            if (lastVisited == dir && canMove) {
                probability += lastVisitedFactor;
            }

            // Apply center bias
            probability += centerBiasFactor * centerBias(loc);

            probabilities[dirIndex] += probability;
        }

        // Find the best direction
        int bestDirectionIndex = -1;
        double bestProbability = Double.NEGATIVE_INFINITY;

        for (int i = 0; i < probabilities.length; i++) {
            if (probabilities[i] > bestProbability && rc.canMove(directions[i])) {
                bestProbability = probabilities[i];
                bestDirectionIndex = i;
            }
        }

        // Move or use bug navigation
        if (bestDirectionIndex != -1 && rc.canMove(directions[bestDirectionIndex])) {
            rc.move(directions[bestDirectionIndex]);
            lastVisited = directions[bestDirectionIndex];
        } else {
            // Fallback to enhanced bug navigation
            bugNavigate(rc);
        }

        // Update enemy robot information
        updateEnemyRobots(rc);
    }

    private static void bugNavigate(RobotController rc) throws GameActionException {
        Direction bestDir = null;
        double lowestVisitedFactor = Double.MAX_VALUE;

        for (Direction dir : directions) {
            if (rc.canMove(dir)) {
                MapLocation loc = rc.getLocation().add(dir);
                double visitedValue = visited[loc.x][loc.y] ? -25 : 0;

                if (visitedValue < lowestVisitedFactor) {
                    lowestVisitedFactor = visitedValue;
                    bestDir = dir;
                }
            }
        }

        // Move to the best direction, if found
        if (bestDir != null) {
            rc.move(bestDir);
        }
    }

    private static int getDirectionIndex(Direction dir) {
        if (dir == Direction.CENTER) return -1;
        return (dir.ordinal() - Direction.NORTH.ordinal() + 8) % 8;
    }

    private static double centerBias(MapLocation loc) {
        int distanceToCenter = Math.abs(loc.x - middleX) + Math.abs(loc.y - middleY);
        return Math.max(0, (map.length + map[0].length) / 2.0 - distanceToCenter) * 0.2;
    }

    public static void updateEnemyRobots(RobotController rc) throws GameActionException{
        // Sensing methods can be passed in a radius of -1 to automatically
        // use the largest possible value.
        RobotInfo[] enemyRobots = rc.senseNearbyRobots(-1, rc.getTeam().opponent());
        if (enemyRobots.length != 0){
            //rc.setIndicatorString("There are nearby enemy robots! Scary!");
            // Save an array of locations with enemy robots in them for possible future use.
            MapLocation[] enemyLocations = new MapLocation[enemyRobots.length];
            for (int i = 0; i < enemyRobots.length; i++){
                enemyLocations[i] = enemyRobots[i].getLocation();
            }
            RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
            // Occasionally try to tell nearby allies how many enemy robots we see.
            /*if (rc.getRoundNum() % 20 == 0){
                for (RobotInfo ally : allyRobots){
                    if (ally != null && ally.location != null && rc.canSendMessage(ally.location, enemyRobots.length)){
                        rc.sendMessage(ally.location, enemyRobots.length);
                    }
                }
            }*/
        }
    }
}
