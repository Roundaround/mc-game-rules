package me.roundaround.gamerulesmod.gametest;

import me.roundaround.allay.api.gametest.ClientGameTest;
import me.roundaround.gamerulesmod.client.gui.screen.GameRuleScreen;
import me.roundaround.trove.gametest.ClientTest;
import me.roundaround.trove.gametest.ClientTestContext;
import me.roundaround.trove.gametest.ClientWorld;
import me.roundaround.trove.gametest.GameTestAssertionException;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.CommonComponents;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * A number below a rule's minimum is marked invalid and keeps Done disabled, the same as text that
 * isn't a number, while the minimum itself is accepted.
 */
@ClientGameTest
public class OutOfRangeValueBlocksSaveTest implements ClientTest {
  private static final String RULE = "random_tick_speed";

  @Override
  public void runTest(ClientTestContext context) {
    try (ClientWorld world = context.worldBuilder().creative().stopTime(true).create()) {
      context.setScreen(() -> new GameRuleScreen(null));
      context.waitForScreen(GameRuleScreen.class);
      EditBox search = context.computeOnClient((mc) -> mc.gui.screen().children().stream()
          .filter(EditBox.class::isInstance)
          .map(EditBox.class::cast)
          .findFirst()
          .orElseThrow(() -> new GameTestAssertionException("the edit screen has no search box")));
      waitUntil(context, () -> ruleBoxes(context, search).size() > 1, "the rule list never loaded");

      context.runOnClient((mc) -> search.setValue(RULE));
      waitUntil(context, () -> ruleBoxes(context, search).size() == 1, "the search did not narrow the list to one rule");
      EditBox input = ruleBoxes(context, search).getFirst();
      Button done = context.widgets(Button.class).stream()
          .filter((button) -> button.getMessage().getString().equals(CommonComponents.GUI_DONE.getString()))
          .findFirst()
          .orElseThrow(() -> new GameTestAssertionException("the edit screen has no Done button"));

      String minimum = context.computeOnClient((mc) -> input.getValue()).equals("0") ? "1" : "0";
      context.runOnClient((mc) -> input.setValue(minimum));
      check(context.computeOnClient((mc) -> done.active), "Done stayed disabled for " + RULE + " = " + minimum);

      context.runOnClient((mc) -> input.setValue("-1"));
      check(!context.computeOnClient((mc) -> done.active), "Done was enabled for " + RULE + " = -1");

      context.setScreen(() -> null);
    }
  }

  private static List<EditBox> ruleBoxes(ClientTestContext context, EditBox search) {
    return context.widgets(EditBox.class).stream().filter((box) -> box != search).toList();
  }

  /** Poll from the test thread; the context helpers hop to the client thread themselves. */
  private static void waitUntil(ClientTestContext context, BooleanSupplier condition, String failure) {
    for (int i = 0; i < 200; i++) {
      if (condition.getAsBoolean()) {
        return;
      }
      context.waitTick();
    }
    throw new GameTestAssertionException(failure);
  }

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new GameTestAssertionException(message);
    }
  }
}
