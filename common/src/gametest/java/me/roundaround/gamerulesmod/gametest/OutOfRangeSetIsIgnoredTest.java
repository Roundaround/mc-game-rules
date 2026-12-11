package me.roundaround.gamerulesmod.gametest;

import com.mojang.datafixers.util.Either;
import me.roundaround.allay.api.gametest.ServerGameTest;
import me.roundaround.gamerulesmod.server.gamerule.GameRulesStorage;
import me.roundaround.trove.gametest.ServerTest;
import me.roundaround.trove.gametest.ServerTestContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;

import java.util.Map;

import static me.roundaround.gamerulesmod.gametest.GameRulesTestSupport.check;
import static me.roundaround.gamerulesmod.gametest.GameRulesTestSupport.op;
import static me.roundaround.gamerulesmod.gametest.GameRulesTestSupport.sendSet;
import static me.roundaround.gamerulesmod.gametest.GameRulesTestSupport.storage;
import static me.roundaround.gamerulesmod.gametest.GameRulesTestSupport.track;
import static me.roundaround.gamerulesmod.gametest.GameRulesTestSupport.value;

/**
 * A value outside a rule's bounds is dropped like any other malformed entry, since vanilla can't
 * save it, while an in-range value in the same packet still applies.
 */
@ServerGameTest
public class OutOfRangeSetIsIgnoredTest implements ServerTest {
  @Override
  public void runTest(ServerTestContext context) {
    ServerPlayer player = context.player();
    op(context, player);
    Either<Boolean, Integer> tickBefore = track(context, GameRules.RANDOM_TICK_SPEED);
    Either<Boolean, Integer> snowBefore = track(context, GameRules.MAX_SNOW_ACCUMULATION_HEIGHT);
    track(context, GameRules.PLAYERS_SLEEPING_PERCENTAGE);
    GameRulesStorage storage = storage(context);
    int tickChanges = storage.getChangeCount(GameRules.RANDOM_TICK_SPEED);
    int snowChanges = storage.getChangeCount(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT);
    int sleepChanges = storage.getChangeCount(GameRules.PLAYERS_SLEEPING_PERCENTAGE);
    int sleep = value(context, GameRules.PLAYERS_SLEEPING_PERCENTAGE).right().orElseThrow() == 0 ? 1 : 0;

    sendSet(context, player, Map.of(
        "minecraft:random_tick_speed", Either.right(-1),
        "minecraft:max_snow_accumulation_height", Either.right(9),
        "minecraft:players_sleeping_percentage", Either.right(sleep)
    ));

    check(value(context, GameRules.RANDOM_TICK_SPEED).equals(tickBefore), "a negative random_tick_speed was applied");
    check(value(context, GameRules.MAX_SNOW_ACCUMULATION_HEIGHT).equals(snowBefore),
        "a max_snow_accumulation_height above 8 was applied");
    check(storage.getChangeCount(GameRules.RANDOM_TICK_SPEED) == tickChanges,
        "an out-of-range random_tick_speed was recorded in the history");
    check(storage.getChangeCount(GameRules.MAX_SNOW_ACCUMULATION_HEIGHT) == snowChanges,
        "an out-of-range max_snow_accumulation_height was recorded in the history");
    check(value(context, GameRules.PLAYERS_SLEEPING_PERCENTAGE).equals(Either.right(sleep)),
        "an in-range value sent alongside out-of-range ones was not applied");
    check(storage.getChangeCount(GameRules.PLAYERS_SLEEPING_PERCENTAGE) == sleepChanges + 1,
        "an in-range value sent alongside out-of-range ones was not recorded");
  }
}
