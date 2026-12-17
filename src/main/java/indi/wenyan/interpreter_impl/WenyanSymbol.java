package indi.wenyan.interpreter_impl;

// TODO: solve the problem of custom ids
public class WenyanSymbol {
    public static String FORMATION_CORE = "「眼」";
    public static String CORE_START = "「啓」";
    public static String CORE_STATUS = "「狀」";
    public static String CORE_JOIN = "「歸」";
    public static String CORE_EXEC = "「執」";
    public static String PRINT = "書";
    public static String SCREEN = "";
    public static String PISTON = "「移」";
    public static String PISTON_PUSH = "「推」";
    public static String PISTON_PULL = "「拉」";
    public static String CRAFTING = "";
    public static String CRAFTING_ARGS = "「参」";
    public static String CRAFTING_CHECK = "「查」";
    public static String POWER = "";
    public static String POWER_BASE = "「天根」";
    public static String POWER_MOD = "「数极」";
    public static String POWER_UP = "「天机」";
    public static String POWER_ANS = "「天意」";
    public static String BLOCK_NAME = "「名」";
    public static String BLOCK_SAME_ITEM = "「同物」";
    public static String BLOCK_SAME_BLOCK = "「同塊」";
    public static String BLOCK_HAS_ENTITY = "「有實」";
    public static String BLOCK_DIRECTION = "「向」";
    public static String ENTITY_POS = "「位」";
    public static String ENTITY_MOVE = "「移」";
    public static String ENTITY_LOOK = "「向」";
    public static String ENTITY_ALIVE = "「活」";
    public static String ENTITY_NAME = "「名」";
    public static String ENTITY_HEIGHT = "「高」";
    public static String VECTOR_TYPE_UP = "「上」";
    public static String VECTOR_TYPE_DOWN = "「下」";
    public static String VECTOR_TYPE_EAST = "「東」";
    public static String VECTOR_TYPE_WEST = "「西」";
    public static String VECTOR_TYPE_SOUTH = "「南」";
    public static String VECTOR_TYPE_NORTH = "「北」";
    public static String VECTOR_Y = "「上下」";
    public static String VECTOR_X = "「東西」";
    public static String VECTOR_Z = "「南北」";
    public static String VECTOR_LENGTH = "「長」";
    public static String VECTOR_LENGTH_SQR = "「方長」";
    public static String VECTOR_OFFSET = "「偏移」";
    public static String VECTOR_TYPE_ZERO = "「零」";

    public static String SemaphoreModule = "「信」";
    public static String SemaphoreModule$acquire = "「獲取」";
    public static String SemaphoreModule$release = "「釋放」";

    public static String BitModule = "「位經」";
    public static String BitModule$leftShift = "「左移」";
    public static String BitModule$rightShift = "「右移」";
    public static String BitModule$zeroFillRightShift = "「補零右移」";
    public static String BitModule$bitAnd = "「位與」";
    public static String BitModule$bitOr = "「位或」";
    public static String BitModule$bitXor = "「異或」";
    public static String BitModule$bitNand = "「與非」";
    public static String BitModule$bitNot = "「位變」";

    public static String CollectionModule = "「集」";
    public static String CollectionModule$disjoint = "「無交」";
    public static String CollectionModule$intersection = "「交集」";
    public static String CollectionModule$difference = "「差集」";
    public static String CollectionModule$reverse = "「反轉」";
    public static String CollectionModule$sort = "「排序」";
    public static String CollectionModule$contains = "「包含」";
    public static String CollectionModule$max = "「最大」";
    public static String CollectionModule$min = "「最小」";

    public static String MathModule = "「算經」";
    public static String MathModule$PI = "「圓周率」";
    public static String MathModule$TAU = "「倍圓周率」";
    public static String MathModule$HALF_PI = "「半圓周率」";
    public static String MathModule$QUARTER_PI = "「四分圓周率」";
    public static String MathModule$E = "「自然常數」";
    public static String MathModule$EULER = "「歐拉常數」";
    public static String MathModule$GOLDEN_RATIO = "「黃金分割數」";
    public static String MathModule$SQRT_2 = "「二之平方根」";
    public static String MathModule$LOG_2 = "「二之對數」";
    public static String MathModule$LOG_10 = "「十之對數」";
    public static String MathModule$sin = "「正弦」";
    public static String MathModule$cos = "「餘弦」";
    public static String MathModule$asin = "「反正弦」";
    public static String MathModule$acos = "「反餘弦」";
    public static String MathModule$tan = "「正切」";
    public static String MathModule$atan = "「反正切」";
    public static String MathModule$atan2 = "「勾股求角」";
    public static String MathModule$hypot = "「勾股求弦」";
    public static String MathModule$log = "「對數」";
    public static String MathModule$exp = "「指數」";
    public static String MathModule$pow = "「冪」";
    public static String MathModule$sqrt = "「平方根」";
    public static String MathModule$abs = "「絕對」";
    public static String MathModule$ceil = "「取頂」";
    public static String MathModule$floor = "「取底」";
    public static String MathModule$round = "「取整」";
    public static String MathModule$signum = "「正負」";

    public static String RandomModule = "「易經」";
    public static String RandomModule$nextInt = "「占數」";
    public static String RandomModule$nextDouble = "「占分」";
    public static String RandomModule$nextTriangle = "「占偏」";
    public static String RandomModule$nextBoolean = "「占爻」";

    public static String StringModule = "「文」";
    public static String StringModule$length = "「長」";
    public static String StringModule$charAt = "「取」";
    public static String StringModule$indexOf = "「尋」";
    public static String StringModule$split = "「分」";
    public static String StringModule$replace = "「換」";
    public static String StringModule$reverse = "「反」";
    public static String StringModule$trim = "「去空」";
    public static String StringModule$contains = "「包含」";
    public static String StringModule$startsWith = "「起始為」";
    public static String StringModule$endsWith = "「結束為」";

    public static String Vec3Module = "「向」";
    public static String Vec3Module$object = "「向」";

    public static String BlockModule = "「塊」";
    public static String BlockModule$search = "「尋」";
    public static String BlockModule$get = "「取」";
    public static String BlockModule$attach = "「附」";

    public static String CommunicateModule = "「通」";
    public static String CommunicateModule$self = "「我」";

    public static String EntityModule = "「实」";
    public static String EntityModule$inspectRange = "「察域之实」";
    public static String EntityModule$nearby = "「近域之实」";
    public static String EntityModule$lineOfSight = "「实之视」";

    public static String ExplosionModule = "「爆」";
    public static String ExplosionModule$lightning = "「雷」";
    public static String ExplosionModule$explode = "「爆」";
    public static String ExplosionModule$ignite = "「燃」";
    public static String ExplosionModule$fireball = "「火球」";

    public static String ItemModule = "「仓」";
    public static String ItemModule$transfer = "「移」";
    public static String ItemModule$read = "「讀」";

    public static String WorldModule = "「信」";
    public static String WorldModule$signalStrength = "「量」";
    public static String WorldModule$emitSignal = "「輸能」";
    public static String WorldModule$changeWeather = "「變天」";

    public static String BlockingQueueModule = "「佇列」";
    public static String BlockingQueueModule$put = "「入」";
    public static String BlockingQueueModule$take = "「取」";
    public static String BlockingQueueModule$offer = "「試入」";
    public static String BlockingQueueModule$poll = "「試取」";
    public static String BlockingQueueModule$peek = "「窺」";
    public static String BlockingQueueModule$size = "「長」";
    public static String BlockingQueueModule$clear = "「清空」";

    public static String LOGIC_FURNACE = "「炉」";
    public static String FURNACE_BURN = "「熔」";
    public static String FURNACE_DOUBLE_BURN = "「倍熔」";
    public static String FURNACE_GET_PROGRESS = "「取熔」";
    public static String FURNACE_GET_MAX_PROGRESS = "「取熔最大」";
}
