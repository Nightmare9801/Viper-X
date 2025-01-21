package ViperX;

// first 16 bits => walls
// next 1 bit => Is ruin present
// next 1 bit => Type Of towers [Enemy or Ally]
// next 2 bits => Types of tower present in 2 bits each
// next 1 bit => Enemy Infestation
// next 3 bit => Enemy Infestation level
// next 1 bit => visited
// next 2 bit => Multiple Factor of x
// next

import battlecode.common.*;

public class Sector {
    static int info = 0;
    static short round = -1;
    public Sector(RobotController rc, MapInfo[] area, boolean isEnemyInfestation, short enemyInfestationLvl, boolean hasVisited) throws GameActionException {
        if (!hasVisited) {
            info = 0;
            return;
        }
        boolean containsRuin = false;
        boolean type = false;
        MapInfo ruinInfo = null;
        short towerType = 0;
        short wall = 0;
        for(MapInfo mi : area) {
            MapLocation loc = mi.getMapLocation();
            if (mi.isWall()) {
                wall |= (short) (1 << ((loc.x << 2) + loc.y));
            } else if (mi.hasRuin()) {
                containsRuin = true;
                if (rc.canSenseLocation(loc) && rc.senseRobotAtLocation(loc) != null) {
                    switch (rc.senseRobotAtLocation(loc).getType()) {
                        case UnitType.LEVEL_ONE_MONEY_TOWER, UnitType.LEVEL_TWO_MONEY_TOWER, UnitType.LEVEL_THREE_DEFENSE_TOWER -> {
                            towerType = 2;
                        }
                        case LEVEL_ONE_PAINT_TOWER, LEVEL_TWO_PAINT_TOWER, LEVEL_THREE_PAINT_TOWER -> {
                            towerType = 1;
                        }
                        case LEVEL_ONE_DEFENSE_TOWER, LEVEL_TWO_DEFENSE_TOWER, LEVEL_THREE_MONEY_TOWER -> {
                            towerType = 3;
                        }
                    }
                    if (rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam())) {
                        type = true;
                    } else {
                        type = false;
                    }
                }
            }
        }
        info |= wall << 16;
        if (containsRuin) {
            info |= 1 << 15;

            if (type) {
                info |= 1 << 14;
            }

            if (towerType != 0) {
                info |= towerType << 12;
            }
        }

        if (isEnemyInfestation) {
            info |= 1 << 11;
            info |= (enemyInfestationLvl & 0b111) << 8;
        }

        info |= 1 << 7;
    }

    // Method to get walls (first 16 bits)
    public static int getWalls() {
        return (info >>> 16) & 0xFFFF;
    }

    // Method to check if a ruin is present
    public static boolean hasRuin() {
        return (info & (1 << 15)) != 0;
    }

    // Method to check the type of towers (enemy or ally)
    public static boolean isAllyTower() {
        return (info & (1 << 14)) != 0;
    }

    // Method to get the type of tower
    public static int getTowerType() {
        return (info >>> 12) & 0b11;
    }

    // Method to check if there is enemy infestation
    public static boolean hasEnemyInfestation() {
        return (info & (1 << 11)) != 0;
    }

    // Method to get the enemy infestation level
    public static int getEnemyInfestationLevel() {
        return (info >>> 8) & 0b111;
    }

    // Method to check if the sector has been visited
    public static boolean hasBeenVisited() {
        return (info & (1 << 7)) != 0;
    }
}
