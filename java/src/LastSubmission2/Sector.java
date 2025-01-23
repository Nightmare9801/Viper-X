package LastSubmission2;

// first 16 bits => non empty paint
// next 1 bit => Is ruin present
// next 1 bit => Type Of towers [Enemy or Ally]
// next 2 bits => Types of tower present in 2 bits each
// next 1 bit => Enemy Infestation
// next 2 bit => Enemy Infestation level
// next 1 bit => visited
// next 4 bit => Number of empty paint
// next 1 bit => is tower present

import battlecode.common.*;

public class Sector {
    int info = 0;
    static short round = -1;
    public Sector(boolean isEnemyInfestation, short enemyInfestationLvl, boolean hasVisited) throws GameActionException {
        if (isEnemyInfestation) {
            info |= 1 << 11;
            info |= (enemyInfestationLvl & 0b11) << 9;
        }

        if (hasVisited) {
            info |= 1 << 8;
        }
        //info |= (startX >> 2) << 6;
        //info |= (startY >> 2) << 4;
        info |= 16 << 4;
    }

    public void update(RobotController rc, MapInfo mi) throws GameActionException {
        boolean hasRuin = false;
        boolean towerIsFriendly = false;
        short towerType = 0;
        short nonEmptyPaint = 0;
        short count = 0;
        MapLocation loc = mi.getMapLocation();
        PaintType paint = mi.getPaint();

        boolean hasTower = false;

        // Track non-empty tiles
        int k = 1 << ((loc.x << 2) + loc.y);
        if (mi.isWall() || paint != PaintType.EMPTY || mi.hasRuin()) {
            nonEmptyPaint |= (short) k;
            count++;
        } else {
            nonEmptyPaint &= (short) ~k;
        }

        // Handle ruins and towers
        if (mi.hasRuin()) {
            hasRuin = true;

            if (rc.canSenseLocation(loc) && rc.senseRobotAtLocation(loc) != null) {
                hasTower = true;
                switch (rc.senseRobotAtLocation(loc).getType()) {
                    case UnitType.LEVEL_ONE_MONEY_TOWER, UnitType.LEVEL_TWO_MONEY_TOWER, UnitType.LEVEL_THREE_DEFENSE_TOWER -> {
                        towerType = 2;
                    }
                    case UnitType.LEVEL_ONE_PAINT_TOWER, UnitType.LEVEL_TWO_PAINT_TOWER, UnitType.LEVEL_THREE_PAINT_TOWER -> {
                        towerType = 1;
                    }
                    case UnitType.LEVEL_ONE_DEFENSE_TOWER, UnitType.LEVEL_TWO_DEFENSE_TOWER, UnitType.LEVEL_THREE_MONEY_TOWER -> {
                        towerType = 3;
                    }
                }

                towerIsFriendly = rc.senseRobotAtLocation(loc).getTeam().equals(rc.getTeam());
            }
        }

        // Update `info` field
        info = 0;
        info |= nonEmptyPaint << 16;
        if (hasRuin) {
            info |= 1 << 15;

            //info &= ~(info & (1 << 3));
            if (hasTower) {
                info |= 1 << 3;
            }

            //info &= ~(info & (0b1 << 14));
            if (towerIsFriendly) {
                info |= 1 << 14;
            }

            //info &= ~(info & (0b111 << 12));
            info |= towerType << 12;
        }

        count = (short) Integer.bitCount(info >> 16);

        info &= ~(info & 16);
        info |= (16 - count);
    }

    public boolean isEnemyInfested() {
        return (info & (1 << 11)) != 0;
    }

    public int getEnemyInfestationLevel() {
        return (info >> 9) & 0b11;
    }

    public boolean hasVisited() {
        return (info & (1 << 8)) != 0;
    }

    public boolean hasRuin() {
        return (info & (1 << 15)) != 0;
    }

    public boolean isTowerFriendly() {
        return (info & (1 << 14)) != 0;
    }

    public int getTowerType() {
        return (info >> 12) & 0b111;
    }

    public boolean isTowerPresent() {
        return (info & 0b100) != 0;
    }

    public int getEmptyPaint() {
        return Math.abs((info >> 12) & 0b111);
    }
}
