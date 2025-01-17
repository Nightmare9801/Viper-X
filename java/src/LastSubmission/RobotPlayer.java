package LastSubmission;

import battlecode.common.*;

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


    static int numSoldier = 0;
    static int numMopper = 0;
    static int numSplasher = 0;
    int numTowers = 0;

    static boolean onMission = false;
    static MapLocation[] attackLoc = new MapLocation[3];
    static boolean[] visitedLoc = new boolean[3];
    static int o = 0;
    static int s = 0;

    static MapLocation currTarget = null;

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
            visited = new boolean[rc.getMapWidth()][rc.getMapHeight()];
            map = new short[rc.getMapWidth()][rc.getMapHeight()];
            enemyActivity = new double[rc.getMapWidth()][rc.getMapHeight()];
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

                //System.out.println("K");

                switch (rc.getType()){
                    case SOLDIER: Soldier.runSoldier(rc); break;
                    case MOPPER: runMopper(rc); break;
                    case SPLASHER: Splasher.runSplashers(rc); break;
                    default: Tower.runTower(rc); break;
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

    private static void withdrawPaint(RobotController rc, int amount) throws GameActionException {
        for(MapInfo info : rc.senseNearbyMapInfos()) {
            MapLocation loc = info.getMapLocation();
            if(info.hasRuin() && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam())) {
                rc.transferPaint(loc, Math.max(-rc.senseRobotAtLocation(loc).getPaintAmount(), -amount));
            }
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
        Message[] msgs = rc.readMessages(-1);
        for(Message msg : msgs) {
            int m = msg.getBytes();
            if((m & 0b1000) == 0b1000 && !onMission) {
                int x = (m >> 26) & 0b111111;
                int y = (m >> 20) & 0b111111;

                currTarget = new MapLocation(x, y);
                onMission = true;
                break;
            }
        }

        if (onMission) {
            if (rc.canSenseLocation(currTarget)) {
                PaintType paint = rc.senseMapInfo(currTarget).getPaint();
                if(rc.canAttack(currTarget)) {
                    if(paint == PaintType.ENEMY_PRIMARY || paint == PaintType.ENEMY_SECONDARY){
                        rc.attack(currTarget);
                        onMission = false;
                        currTarget = null;
                    }
                } else {
                    Direction dir = bugNavigate(rc.getLocation(), currTarget, rc);
                    if(dir != null && rc.canMove(dir)) {
                        rc.move(dir);
                    } else {
                        Direction moveDir = rc.getLocation().directionTo(currTarget);
                        if (rc.canMove(moveDir)) {
                            rc.move(moveDir);
                        } else {
                            System.out.println("Cannot move towards " + currTarget + " directly.");
                        }
                    }
                }
            } else {
                Direction dir = bugNavigate(rc.getLocation(), currTarget, rc);
                if (dir != null && rc.canMove(dir)) {
                    rc.move(dir);
                } else {
                    Direction moveDir = rc.getLocation().directionTo(currTarget);
                    if (rc.canMove(moveDir)) {
                        rc.move(moveDir);
                    } else {
                        System.out.println("Cannot move towards " + currTarget + " directly.");
                    }
                }
            }
        } else {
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
                    int x = (msg >> 26) & 0b111111;
                    int y = (msg >> 20) & 0b111111;
                    enemyActivity[x][y] += enemyActivityFactor / 2;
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
                    int cords = (loc.x << 26) | (loc.y << 20) | 1;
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
        }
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
}
