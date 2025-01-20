package ViperX;

import battlecode.common.*;

import java.util.Random;

public class Splasher {

    static MapLocation currTarget = null;
    static boolean onMission = false;
    static MapLocation[] attackLoc = new MapLocation[3];
    static boolean[] visitedLoc = new boolean[3];
    static int o = 0;
    static int s = 0;

    static boolean[][] visited = null;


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

    static Direction lastVisited = null;


    public static void runSplashers(RobotController rc) throws GameActionException {
        if (visited == null) {
            visited = new boolean[rc.getMapWidth()][rc.getMapHeight()];
        }

        // Attack logic

        if(!onMission) {
            Message[] msgs = rc.readMessages(-1);
            for(Message msg : msgs) {
                int z = msg.getBytes();
                if((z & 0b100) == 0b100){
                    System.out.println("Moving towards target !!!!!!!!!!!!!!!!!!!!!!");
                    int x = (z >> 26) & 0b111111;
                    int y = (z >> 20) & 0b111111;
                    System.out.println("x : "+ x + " y: "+ y);
                    if(s < 3){
                        attackLoc[s] = new MapLocation(x, y);
                    }
                    //System.out.println("Turning on on Mission");
                    //onMission = true;
                    //System.out.println(onMission);
                    s++;
                }
            }
        }

        if(onMission) {
            boolean withinRange = isWithinRange(rc);

            attack(rc, withinRange);

        } else {


            boolean hasMoved = false;
            /*for(MapInfo info : rc.senseNearbyMapInfos()){
                MapLocation loc = info.getMapLocation();
                if (info.hasRuin() && rc.canSenseLocation(loc) && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam().opponent())) {
                    hasMoved = true;
                    currTarget = loc;
                    boolean isAttackeable = true;
                    while (isAttackeable && rc.senseRobotAtLocation(currTarget) != null && rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                        if (rc.canAttack(currTarget)) {
                            rc.setIndicatorString("Attacking " + currTarget);
                            rc.attack(currTarget);
                        } else {
                            isAttackeable = false;
                        }
                    }

                    if (!rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                        currTarget = null;
                    } else {
                        Direction dir = PathFind.bugNavigate(rc.getLocation(), currTarget, rc);
                        if (dir != null && rc.canMove(dir)) {
                            rc.move(dir);
                        } else {
                            Direction moveDir = rc.getLocation().directionTo(currTarget);
                            if (rc.canMove(moveDir)) {
                                rc.move(moveDir);
                                lastVisited = moveDir;
                            } else {
                                System.out.println("Cannot move towards " + currTarget + " directly.");
                            }
                        }
                    }
                } else if(rc.canSenseLocation(loc) && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam().opponent())) {
                    int ID = rc.senseRobotAtLocation(loc).getID();

                    hasMoved = true;
                    currTarget = loc;
                    boolean isAttackeable = true;
                    while (isAttackeable && rc.senseRobotAtLocation(currTarget) != null && rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                        if (rc.canAttack(currTarget)) {
                            rc.setIndicatorString("Attacking " + currTarget);
                            rc.attack(currTarget);
                        } else {
                            isAttackeable = false;
                        }
                    }

                    if (!rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                        currTarget = null;
                    } else {
                        Direction dir = PathFind.bugNavigate(rc.getLocation(), currTarget, rc);
                        if (dir != null && rc.canMove(dir)) {
                            rc.move(dir);
                        } else {
                            Direction moveDir = rc.getLocation().directionTo(currTarget);
                            if (rc.canMove(moveDir)) {
                                rc.move(moveDir);
                                lastVisited = moveDir;
                            } else {
                                System.out.println("Cannot move towards " + currTarget + " directly.");
                            }
                        }
                    }
                }
            }*/

            for(RobotInfo enemy : rc.senseNearbyRobots()){
                if (rc.canSenseLocation(enemy.getLocation())) continue;
                MapInfo info = rc.senseMapInfo(enemy.getLocation());
                MapLocation loc = enemy.getLocation();
                if (info.hasRuin()) {
                    hasMoved = true;
                    currTarget = loc;
                    boolean isAttackeable = true;
                    while (isAttackeable && rc.senseRobotAtLocation(currTarget) != null && rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                        if (rc.canAttack(currTarget)) {
                            rc.setIndicatorString("Attacking " + currTarget);
                            rc.attack(currTarget);
                        } else {
                            isAttackeable = false;
                        }
                    }

                    if (!rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                        currTarget = null;
                    } else {
                        Direction dir = PathFind.bugNavigate(rc.getLocation(), currTarget, rc);
                        if (dir != null && rc.canMove(dir)) {
                            rc.move(dir);
                        } else {
                            Direction moveDir = rc.getLocation().directionTo(currTarget);
                            if (rc.canMove(moveDir)) {
                                rc.move(moveDir);
                                lastVisited = moveDir;
                            } else {
                                System.out.println("Cannot move towards " + currTarget + " directly.");
                            }
                        }
                    }
                } else {
                    hasMoved = true;
                    currTarget = loc;
                    boolean isAttackeable = true;
                    while (isAttackeable && rc.senseRobotAtLocation(currTarget) != null && rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                        if (rc.canAttack(currTarget)) {
                            rc.setIndicatorString("Attacking " + currTarget);
                            rc.attack(currTarget);
                        } else {
                            isAttackeable = false;
                        }
                    }

                    if (!rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                        currTarget = null;
                    } else {
                        Direction dir = PathFind.bugNavigate(rc.getLocation(), currTarget, rc);
                        if (dir != null && rc.canMove(dir)) {
                            rc.move(dir);
                        } else {
                            Direction moveDir = rc.getLocation().directionTo(currTarget);
                            if (rc.canMove(moveDir)) {
                                rc.move(moveDir);
                                lastVisited = moveDir;
                            } else {
                                System.out.println("Cannot move towards " + currTarget + " directly.");
                            }
                        }
                    }
                }
            }

            if(!hasMoved) {
                short[] probabilities = new short[8];
                MapLocation currentLocation = rc.getLocation();
                boolean hasAttacked = false;

                for (MapInfo tile : rc.senseNearbyMapInfos()) {
                    MapLocation loc = tile.getMapLocation();
                    Direction dir = currentLocation.directionTo(loc);
                    int di = Utils.getDirectionIndex(dir);
                    if (di < 0) continue;

                    PaintType type = tile.getPaint();
                    if (type == PaintType.EMPTY || type == PaintType.ENEMY_PRIMARY || type == PaintType.ENEMY_SECONDARY) {
                        probabilities[di] += 10;

                        if(!hasAttacked && rc.canAttack(loc) && !tile.hasRuin() && !tile.isWall()) {
                            hasAttacked = true;
                            rc.setIndicatorString("Attacking: " + loc);
                            rc.attack(loc);
                        }
                    } else if (type == PaintType.ALLY_PRIMARY || type == PaintType.ALLY_SECONDARY) {
                        probabilities[di] += -5;
                    } else {
                        probabilities[di] -= 2;
                    }

                    if(rc.canMove(dir)) {
                        probabilities[di] += 10;
                    }

                    if(tile.isWall()) {
                        probabilities[di] -= 100;
                    }

                    if(dir == lastVisited) {
                        probabilities[di] += 30;
                    }

                    if(tile.hasRuin() && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam())) {
                        probabilities[di] -= 60;
                    }
                }

                int bestI = 0;
                for (int i = 1; i < 8; i++) {
                    /*if(rc.senseMapInfo(rc.getLocation().add(directions[i])).isWall()) {
                        continue;
                    }*/
                    if (probabilities[i] > probabilities[bestI]) {
                        bestI = i;
                    }
                }

                Direction desiredDir = directions[bestI];
                MapLocation newLocation = currentLocation.add(desiredDir);
                if (rc.canMove(desiredDir) && !visited[newLocation.x][newLocation.y]) {
                    rc.move(desiredDir);
                    lastVisited = desiredDir;
                    //visited[newLocation.x][newLocation.y] = true; // Mark the location as visited
                }

                //MapInfo currentTile = rc.senseMapInfo(rc.getLocation());
                if (!hasAttacked) {
                    for (MapInfo tile : rc.senseNearbyMapInfos()) {
                        MapLocation loc = tile.getMapLocation();
                        if (tile.getPaint().isAlly() || !rc.canAttack(loc) || tile.isWall()) continue;

                        boolean hasEnemyRobot = rc.senseRobotAtLocation(loc) != null && !rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam());
                        if (tile.hasRuin()) {
                            if (hasEnemyRobot) {
                                rc.attack(loc);
                                break;
                            }
                        } else if (!hasEnemyRobot) {
                            rc.attack(loc);
                            break;
                        }
                    }
                }
            }
        }
    }

    private static void attack(RobotController rc, boolean withinRange) throws GameActionException {
        if (withinRange) {
            boolean isAttackeable = true;
            while(isAttackeable && rc.senseRobotAtLocation(attackLoc[o]) != null && rc.senseRobotAtLocation(attackLoc[o]).getTeam().equals(rc.getTeam().opponent())){
                if (rc.canAttack(attackLoc[o])) {
                    System.out.println("Attacking " + attackLoc[o]);
                    rc.attack(attackLoc[o]);
                } else {
                    isAttackeable = false;
                }
            }

            if(!rc.senseRobotAtLocation(attackLoc[o]).getTeam().equals(rc.getTeam().opponent())) {
                if(o < 2) {
                    o++;
                } else {
                    System.out.println("Setting of Mission.");
                    onMission = false;
                }
            } else {
                Direction dir = PathFind.bugNavigate(rc.getLocation(), attackLoc[o], rc);
                if(dir != null && rc.canMove(dir)) {
                    rc.move(dir);
                } else {
                    Direction moveDir = rc.getLocation().directionTo(attackLoc[o]);
                    if (rc.canMove(moveDir)) {
                        rc.move(moveDir);
                    } else {
                        System.out.println("Cannot move towards " + attackLoc[o] + " directly.");
                    }
                }
            }
        } else {
            Direction dir = PathFind.bugNavigate(rc.getLocation(), attackLoc[o], rc);
            if(dir != null && rc.canMove(dir)) {
                rc.move(dir);
            } else {
                Direction moveDir = rc.getLocation().directionTo(attackLoc[o]);
                if (rc.canMove(moveDir)) {
                    rc.move(moveDir);
                } else {
                    System.out.println("Cannot move towards " + attackLoc[o] + " directly.");
                }
            }
        }
    }

    private static boolean isWithinRange(RobotController rc) throws GameActionException {
        //System.out.println("On Mission !!!!!!!!!!");
        MapInfo[] infos = rc.senseNearbyMapInfos();
        boolean withinRange = false;
        for(MapInfo info : infos) {
            MapLocation loc = info.getMapLocation();
            if(loc.equals(attackLoc[o])) {
                if(info.hasRuin() && rc.senseRobotAtLocation(attackLoc[o]) != null && rc.senseRobotAtLocation(attackLoc[o]).getTeam().equals(rc.getTeam().opponent())) {
                    withinRange = true;
                } else {
                    if(o < 2) {
                        visitedLoc[o] = true;
                        o++;
                    } else {
                        System.out.println("Setting of Mission.");
                        onMission = false;
                    }
                }
                break;
            } else if (info.hasRuin() && rc.canSenseLocation(loc) && rc.senseRobotAtLocation(loc) != null && rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam().opponent())) {
                currTarget = loc;
                boolean isAttackeable = true;
                while(isAttackeable && rc.senseRobotAtLocation(currTarget) != null && rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())){
                    if (rc.canAttack(currTarget)) {
                        System.out.println("Attacking " + currTarget);
                        rc.attack(currTarget);
                    } else {
                        isAttackeable = false;
                    }
                }

                if(rc.canSenseLocation(currTarget) && rc.senseRobotAtLocation(currTarget) == null) {
                    currTarget = null;
                } else if(!rc.senseRobotAtLocation(currTarget).getTeam().equals(rc.getTeam().opponent())) {
                    currTarget = null;
                } else {
                    Direction dir = PathFind.bugNavigate(rc.getLocation(), currTarget, rc);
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
            }
        }
        return withinRange;
    }
}
