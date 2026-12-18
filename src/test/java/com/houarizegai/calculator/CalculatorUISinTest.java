package com.houarizegai.calculator;

import com.houarizegai.calculator.theme.ThemeLoader;
import com.houarizegai.calculator.theme.properties.Theme;
import com.houarizegai.calculator.ui.CalculatorUI;
import com.houarizegai.calculator.util.ColorUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JTextField;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * UI-flow tests for the sin button. They need a display and are skipped when headless.
 * The private Swing fields are reached by reflection (test scope only). The frame is created
 * on the test thread, not on the EDT, which is acceptable for a test of this size.
 */
class CalculatorUISinTest {

    private CalculatorUI calculatorUI;
    private JFrame window;
    private JTextField inputScreen;
    private JComboBox<?> comboCalculatorType;
    private JComboBox<?> comboTheme;
    private JButton btnSin;
    private JButton btnRoot;
    private JButton btn1;
    private final Map<String, JButton> buttons = new HashMap<>();

    @BeforeEach
    void setUp() throws Exception {
        Assumptions.assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display");

        calculatorUI = new CalculatorUI();
        window = (JFrame) field("window");
        inputScreen = (JTextField) field("inputScreen");
        comboCalculatorType = (JComboBox<?>) field("comboCalculatorType");
        comboTheme = (JComboBox<?>) field("comboTheme");
        btnSin = (JButton) field("btnSin");
        btnRoot = (JButton) field("btnRoot");
        btn1 = (JButton) field("btn1");

        for (int digit = 0; digit <= 9; digit++) {
            buttons.put(String.valueOf(digit), (JButton) field("btn" + digit));
        }
        buttons.put(".", (JButton) field("btnPoint"));
        buttons.put("+", (JButton) field("btnAdd"));
        buttons.put("-", (JButton) field("btnSub"));
        buttons.put("*", (JButton) field("btnMul"));
        buttons.put("/", (JButton) field("btnDiv"));
        buttons.put("=", (JButton) field("btnEqual"));
        buttons.put("C", (JButton) field("btnC"));
        buttons.put("<-", (JButton) field("btnBack"));
        buttons.put("sin", btnSin);
        buttons.put("√", btnRoot);

        comboCalculatorType.setSelectedItem("Scientific");
    }

    @AfterEach
    void tearDown() {
        // Runs even when setUp was aborted by the headless assumption. dispose() only: the frame
        // uses EXIT_ON_CLOSE, so a window-closing event would System.exit the surefire fork.
        if (window != null) {
            window.dispose();
        }
    }

    @Test
    void pendingAdditionSurvivesSin() {
        press("2", "+", "1", "sin", "=");
        assertEquals("2.8414709848", shown());
    }

    @Test
    void sinThenOperatorUsesSinResult() {
        press("1", "sin", "+", "1", "=");
        assertEquals("1.8414709848", shown());
    }

    @Test
    void sinAfterMultiplicationByZero() {
        press("3", "*", "0", "sin", "=");
        assertEquals("0", shown());
    }

    @Test
    void nestedSin() {
        press("1", "sin", "sin");
        assertEquals("0.7456241417", shown());
    }

    @Test
    void typingAfterSinStartsNewNumber() {
        press("1", "sin", "5");
        assertEquals("5", shown());
    }

    @Test
    void sinOfEqualsResult() {
        press("3", "+", "4", "=", "sin");
        assertEquals("0.6569865987", shown());
    }

    @Test
    void sinIgnoredRightAfterOperatorAndPendingOperationKept() {
        press("5", "+", "sin");
        assertEquals("5", shown());

        press("3", "=");
        assertEquals("8", shown());
    }

    @Test
    void sinIgnoredOnInfinityAndClearResets() {
        press("1", "/", "0", "=");
        assertEquals("Infinity", shown());

        assertDoesNotThrow(() -> press("sin"));
        assertEquals("Infinity", shown());

        press("C");
        assertEquals("0", shown());
    }

    @Test
    void sinIgnoredWhenDisplayIsNotAPlainNumber() {
        for (String text : new String[]{"NaN", "1.0E30", "-Infinity"}) {
            inputScreen.setText(text);
            assertDoesNotThrow(() -> press("sin"));
            assertEquals(text, shown());
        }
    }

    @Test
    void clearResetsSinResultAndNextSinIsFresh() {
        press("1", "sin", "C");
        assertEquals("0", shown());

        press("sin");
        assertEquals("0", shown());
    }

    @Test
    void backspaceAfterSinEditsTheText() {
        press("1", "sin");
        assertEquals("0.8414709848", shown());

        assertDoesNotThrow(() -> press("<-"));
        assertEquals("0.841470984", shown());
    }

    @Test
    void squareRootBehaviourIsUnchanged() {
        press("9", "√");
        assertEquals("3", shown());
    }

    @Test
    void squareRootStillReplacesPendingOperation() {
        // Guards that existing sqrt behaviour was not touched (FR-14); not a requirement of sin.
        press("2", "+", "9", "√", "=");
        assertEquals("3", shown());
    }

    @Test
    void visibilityFollowsCalculatorType() {
        comboCalculatorType.setSelectedItem("Standard");
        assertFalse(btnSin.isVisible());
        comboCalculatorType.setSelectedItem("Scientific");
        assertTrue(btnSin.isVisible());
        comboCalculatorType.setSelectedItem("Standard");
        assertFalse(btnSin.isVisible());
        comboCalculatorType.setSelectedItem("Scientific");
        assertTrue(btnSin.isVisible());
    }

    @Test
    void sinButtonHasExpectedBoundsAndDoesNotOverlap() {
        window.validate();
        Container content = window.getContentPane();
        content.validate();

        Rectangle bounds = btnSin.getBounds();
        assertEquals(new Rectangle(380, 400, 80, 70), bounds);
        assertTrue(new Rectangle(0, 0, content.getWidth(), content.getHeight()).contains(bounds),
                "sin button is clipped by the content pane");

        for (Component other : content.getComponents()) {
            if (other != btnSin && other.isVisible()) {
                assertFalse(bounds.intersects(other.getBounds()), "overlaps " + other);
            }
        }
    }

    @Test
    void sinButtonFollowsEveryTheme() {
        Assumptions.assumeTrue(comboTheme.getItemCount() > 0, "no themes loaded");
        Map<String, Theme> themes = ThemeLoader.loadThemes();

        for (int i = 0; i < comboTheme.getItemCount(); i++) {
            String name = (String) comboTheme.getItemAt(i);
            Theme theme = themes.get(name);
            assertNotNull(theme, "unknown theme " + name);

            comboTheme.setSelectedItem(name);

            assertEquals(ColorUtil.hex2Color(theme.getTextColor()), btnSin.getForeground(), name);
            assertEquals(ColorUtil.hex2Color(theme.getOperatorBackground()), btnSin.getBackground(), name);
            assertEquals(btnRoot.getForeground(), btnSin.getForeground(), name);
            assertEquals(btnRoot.getBackground(), btnSin.getBackground(), name);
        }
    }

    @Test
    void sinButtonLooksLikeTheOtherButtons() {
        assertTrue(btnSin.getToolTipText().contains("radians"));
        assertEquals(btn1.getFont().getFamily(), btnSin.getFont().getFamily());
        assertEquals(28, btnSin.getFont().getSize());
        assertEquals(Cursor.HAND_CURSOR, btnSin.getCursor().getType());
        assertFalse(btnSin.isFocusable());
    }

    private Object field(String name) throws Exception {
        Field field = CalculatorUI.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(calculatorUI);
    }

    /** Presses each token: a known button name, otherwise every character as a digit or point. */
    private void press(String... tokens) {
        for (String token : tokens) {
            JButton button = buttons.get(token);
            if (button != null) {
                button.doClick(0);
            } else {
                for (char c : token.toCharArray()) {
                    buttons.get(String.valueOf(c)).doClick(0);
                }
            }
        }
    }

    private String shown() {
        return inputScreen.getText();
    }
}
