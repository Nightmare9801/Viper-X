package ViperX;

import battlecode.common.*;

import java.util.HashMap;
import java.util.Random;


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


    int numSoldier = 0;
    int numMopper = 0;
    int numSplasher = 0;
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
                    case SPLASHER: break; // Consider upgrading examplefuncsplayer to use splashers!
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
        // Pick a random robot type to build.
        int robotType = rng.nextInt(3);
        /*if (robotType == 0 && rc.canBuildRobot(UnitType.SOLDIER, nextLoc)){
            rc.buildRobot(UnitType.SOLDIER, nextLoc);
            System.out.println("BUILT A SOLDIER");
        }
        else */ if (rc.canBuildRobot(UnitType.MOPPER, nextLoc)){
            rc.buildRobot(UnitType.MOPPER, nextLoc);
            System.out.println("BUILT A MOPPER");
        }/*
        else if (robotType == 2 && rc.canBuildRobot(UnitType.SPLASHER, nextLoc)){
            // rc.buildRobot(UnitType.SPLASHER, nextLoc);
            // System.out.println("BUILT A SPLASHER");
            rc.setIndicatorString("SPLASHER NOT IMPLEMENTED YET");
        }*/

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
            }
        }

        // TODO: can we attack other bots?
    }


    /**
     * Run a single turn for a Soldier.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runSoldier(RobotController rc) throws GameActionException{
        // Sense information about all visible nearby tiles.
        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();
        // Search for a nearby ruin to complete.
        MapInfo curRuin = null;
        for (MapInfo tile : nearbyTiles){
            if (tile.hasRuin()){
                curRuin = tile;
            }
        }
        if (curRuin != null){
            MapLocation targetLoc = curRuin.getMapLocation();
            Direction dir = rc.getLocation().directionTo(targetLoc);
            if (rc.canMove(dir))
                rc.move(dir);
            // Mark the pattern we need to draw to build a tower here if we haven't already.
            MapLocation shouldBeMarked = curRuin.getMapLocation().subtract(dir);
            if (rc.senseMapInfo(shouldBeMarked).getMark() == PaintType.EMPTY && rc.canMarkTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc)){
                rc.markTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc);
                System.out.println("Trying to build a tower at " + targetLoc);
            }
            // Fill in any spots in the pattern with the appropriate paint.
            for (MapInfo patternTile : rc.senseNearbyMapInfos(targetLoc, 8)){
                if (patternTile.getMark() != patternTile.getPaint() && patternTile.getMark() != PaintType.EMPTY){
                    boolean useSecondaryColor = patternTile.getMark() == PaintType.ALLY_SECONDARY;
                    if (rc.canAttack(patternTile.getMapLocation()))
                        rc.attack(patternTile.getMapLocation(), useSecondaryColor);
                }
            }
            // Complete the ruin if we can.
            if (rc.canCompleteTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc)){
                rc.completeTowerPattern(UnitType.LEVEL_ONE_PAINT_TOWER, targetLoc);
                rc.setTimelineMarker("Tower built", 0, 255, 0);
                System.out.println("Built a tower at " + targetLoc + "!");
            }
        }

        // Move and attack randomly if no objective.
        Direction dir = directions[rng.nextInt(directions.length)];
        MapLocation nextLoc = rc.getLocation().add(dir);
        if (rc.canMove(dir)){
            rc.move(dir);
        }
        // Try to paint beneath us as we walk to avoid paint penalties.
        // Avoiding wasting paint by re-painting our own tiles.
        MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
        if (!currentTile.getPaint().isAlly() && rc.canAttack(rc.getLocation())){
            rc.attack(rc.getLocation());
        }
    }


    /**
     * Run a single turn for a Mopper.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runMopper(RobotController rc) throws GameActionException{
        double enemyActivityFactor = 78;
        double enemyDecayFactor = 15;
        double enemyTileCanMove = 10;
        double wall = 10.0;
        double canMoveFactor = 10.0;
        double lastVisitedFactor = 20.5;
        double centerBiasFactor = 20.0;
        double visitedFactor = 50.0;

        MapInfo[] nearbyTiles = rc.senseNearbyMapInfos();

        boolean moved = false;

        //Direction[] dirs = new Direction[8];

        double[] probabilities = new double[8];

        Message[] messages = rc.readMessages(-1);
        for (Message m : messages) {
            int msg = m.getBytes();
            if((msg & 1) == 1){
                int x = msg >> 20;
                int y = msg >> 8;
                enemyActivity[x][y] += enemyActivityFactor / 2;
            }
            System.out.println("Received msg !!!!!!!!!!!!!!!!!!");
        }

        for(MapInfo tile : nearbyTiles) {
            MapLocation loc = tile.getMapLocation();
            Direction dir = rc.getLocation().directionTo(tile.getMapLocation());
            double probability = 0;

            boolean canMove = rc.canMove(dir);

            PaintType type = tile.getPaint();

            // Handle enemy paint
            if (type == PaintType.ENEMY_PRIMARY || type == PaintType.ENEMY_SECONDARY) {
                if (rc.canAttack(loc)) {
                    rc.attack(loc);
                }

                enemyActivity[loc.x][loc.y] += enemyActivityFactor;

                // Broadcast enemy location to nearby allies
                int coords = (loc.x << 20) | (loc.y << 8) | 1;
                RobotInfo[] allyRobots = rc.senseNearbyRobots(-1, rc.getTeam());
                for (RobotInfo ally : allyRobots) {
                    try {
                        if (ally != null && ally.location != null && rc.canSendMessage(ally.location, coords)) {
                            rc.sendMessage(ally.location, coords);
                        }
                    } catch (NullPointerException e) {
                        System.out.println("Oops! Wrong person.");
                    }
                }

                if (canMove) {
                    probability += enemyTileCanMove;
                }
            } else {
                // Adjust probability based on paint type
                probability += (type == PaintType.EMPTY) ? 0.1 : 0.3;
            }

            probability += visited[loc.x][loc.y] ? -visitedFactor / 2 : visitedFactor;

            // Adjust probability based on tile features
            if (tile.hasRuin()) {
                map[loc.x][loc.y] = 3;
            } else if (tile.isWall()) {
                map[loc.x][loc.y] = 4;
                probability -= wall;
            } else if (tile.isPassable()) {
                map[loc.x][loc.y] = 2;
                probability += canMove ? canMoveFactor : -canMoveFactor;
            } else {
                map[loc.x][loc.y] = -1;
            }

            // Factor in movement readiness
            probability += rc.isMovementReady() ? 0.6 : -10;

            // Decay enemy activity influence
            double enemyActivityLevel = enemyActivity[loc.x][loc.y];
            if (enemyActivityLevel > 0) {
                enemyActivity[loc.x][loc.y] -= enemyDecayFactor;
                probability += enemyActivityLevel;
            }

            if(lastVisited == dir && canMove) {
                probability += lastVisitedFactor;
            }

            probability += enemyActivity[loc.x][loc.y];

            int l = getDirectionIndex(dir);
            if(l > -1){
                probabilities[l] += probability + centerBiasFactor * centerBias(loc);
            }
        }

        int bestI = 0;

        for(int i = 0; i < 8; i++) {
            if(probabilities[i] == 0.0) {
                continue;
            }
            if(probabilities[bestI] < probabilities[i]) {
                bestI = i;
            }
        }

        if(probabilities[bestI] > 0 && rc.canMove(directions[bestI])){
            rc.move(directions[bestI]);
        }

        lastVisited = directions[bestI];
        rc.setIndicatorString(probabilities[bestI] + ", " + directions[bestI] + ", " + probabilityValue);

        //*/
        // We can also move our code into different methods or classes to better organize it!
        updateEnemyRobots(rc);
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
            if (rc.getRoundNum() % 20 == 0){
                for (RobotInfo ally : allyRobots){
                    if (rc.canSendMessage(ally.location, enemyRobots.length)){
                        rc.sendMessage(ally.location, enemyRobots.length);
                    }
                }
            }
        }
    }
}
