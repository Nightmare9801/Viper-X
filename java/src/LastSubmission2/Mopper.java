package LastSubmission2;

import battlecode.common.*;

public class Mopper {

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

    static MapLocation currTarget = null;

    static boolean[][] visited = null;

    static double[][] enemyActivity = null;

    static short[][] map = null;

    static Direction lastVisited = null;

    static boolean onMission = false;

    static int middleX = 0;
    static int middleY = 0;

    /**
     * Run a single turn for a Mopper.
     * This code is wrapped inside the infinite loop in run(), so it is called once per turn.
     */
    public static void runMopper(RobotController rc) throws GameActionException {

        if (middleX == 0 || middleY == 0) {
            visited = new boolean[rc.getMapWidth()][rc.getMapHeight()];
            map = new short[rc.getMapWidth()][rc.getMapHeight()];
            enemyActivity = new double[rc.getMapWidth()][rc.getMapHeight()];
            middleX = visited.length >> 1;
            middleY = visited[0].length >> 1;
        }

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
                    /*Direction dir = bugNavigate(rc.getLocation(), currTarget, rc);
                    if(dir != null && rc.canMove(dir)) {
                        rc.move(dir);
                    } else {
                        Direction moveDir = rc.getLocation().directionTo(currTarget);
                        if (rc.canMove(moveDir)) {
                            rc.move(moveDir);
                        } else {
                            System.out.println("Cannot move towards " + currTarget + " directly.");
                        }
                    }*/
                    PathFind.bug2(rc, currTarget);
                }
            } else {
                /*Direction dir = bugNavigate(rc.getLocation(), currTarget, rc);
                if (dir != null && rc.canMove(dir)) {
                    rc.move(dir);
                } else {
                    Direction moveDir = rc.getLocation().directionTo(currTarget);
                    if (rc.canMove(moveDir)) {
                        rc.move(moveDir);
                    } else {
                        System.out.println("Cannot move towards " + currTarget + " directly.");
                    }
                }*/
                PathFind.bug2(rc, currTarget);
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
                int dirIndex = Utils.getDirectionIndex(dir);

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

    private static double centerBias(MapLocation loc) {
        int distanceToCenter = Math.abs(loc.x - middleX) + Math.abs(loc.y - middleY);
        return Math.max(0, (map.length + map[0].length) / 2.0 - distanceToCenter) * 0.2;
    }
}
