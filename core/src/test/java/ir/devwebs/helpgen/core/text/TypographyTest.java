package ir.devwebs.helpgen.core.text;

import static org.junit.Assert.*;

import org.junit.Test;

public class TypographyTest {
    /**
     * <------------------------------------------------------------------------>
     * | Verify that preserves formatting and input.                            |
     * >------------------------------------------------------------------------<
     */
    @Test
    public void preservesFormattingAndInput() {
        String tokens =
                " §a{player} %vault_balance% https://devwebs.ir تنظیمات menu.filler /hg view create"
                    + " example";
        assertEquals("&c&lʜᴇʟᴘ" + tokens, Typography.smallCaps("&c&lHelp" + tokens));
        assertEquals("&b/tutorial use", Typography.smallCaps("&b/tutorial use"));
    }
}
