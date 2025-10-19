package com.spreadsheet;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class SpreadSheetTest {

    private SpreadSheet sheet;

    @BeforeEach
    void setUp() {
        sheet = new SpreadSheet();
    }

    @Test
    void testSetAndGetSimpleCellValue() {
        sheet.setCellValue("A1", 13);
        assertEquals(13, sheet.getCellValue("A1"), "Should retrieve the value of A1.");
    }

    @Test
    void testSimpleFormula() {
        sheet.setCellValue("A1", 13);
        sheet.setCellValue("A2", 14);
        sheet.setCellValue("A3", "=A1+A2");
        assertEquals(27, sheet.getCellValue("A3"), "A3 should be the sum of A1 and A2.");
    }

    @Test
    void testChainedFormulas() {
        sheet.setCellValue("A1", 10);
        sheet.setCellValue("A2", 20);
        sheet.setCellValue("A3", "=A1+A2"); // A3 = 30
        sheet.setCellValue("A4", "=A3+A1"); // A4 = 30 + 10 = 40
        assertEquals(40, sheet.getCellValue("A4"), "A4 should evaluate chained formulas correctly.");
    }

    @Test
    void testFormulaUpdatePropagation() {
        sheet.setCellValue("A1", 10);
        sheet.setCellValue("A2", 20);
        sheet.setCellValue("A3", "=A1+A2");
        assertEquals(30, sheet.getCellValue("A3"), "Initial value of A3 should be 30.");

        // Update a dependency
        sheet.setCellValue("A1", 15);
        assertEquals(35, sheet.getCellValue("A3"), "A3 should update when A1 changes.");
    }
    
    @Test
    void testDeepFormulaUpdatePropagation() {
        sheet.setCellValue("A1", 1);
        sheet.setCellValue("A2", "=A1+1"); // A2 = 2
        sheet.setCellValue("A3", "=A2+1"); // A3 = 3
        sheet.setCellValue("A4", "=A3+1"); // A4 = 4
        assertEquals(4, sheet.getCellValue("A4"));
        
        // Update the root dependency
        sheet.setCellValue("A1", 5);
        assertEquals(8, sheet.getCellValue("A4"), "A4 should reflect the deep change from A1.");
    }

    @Test
    void testGetNonExistentCell() {
        assertEquals(0, sheet.getCellValue("Z99"), "Non-existent cells should be treated as 0.");
    }

    @Test
    void testFormulaWithNonExistentCell() {
        sheet.setCellValue("A1", 10);
        sheet.setCellValue("A2", "=A1+B1"); // B1 does not exist
        assertEquals(10, sheet.getCellValue("A2"), "Formula should treat non-existent cell B1 as 0.");
    }

    @Test
    void testCircularDependency() {
        sheet.setCellValue("A1", "=A2");
        sheet.setCellValue("A2", "=A1");
        Exception exception = assertThrows(IllegalStateException.class, () -> {
            sheet.getCellValue("A1");
        });
        assertTrue(exception.getMessage().contains("Circular dependency detected"));
    }

    @Test
    void testComplexCircularDependency() {
        sheet.setCellValue("A1", "=A2+B1");
        sheet.setCellValue("A2", "=A3");
        sheet.setCellValue("A3", "=A1");
        sheet.setCellValue("B1", 100);

        Exception exception = assertThrows(IllegalStateException.class, () -> {
            sheet.getCellValue("A1");
        });
        assertTrue(exception.getMessage().contains("Circular dependency detected"));
    }

    @Test
    void testSelfReference() {
        sheet.setCellValue("A1", "=A1");
        Exception exception = assertThrows(IllegalStateException.class, () -> {
            sheet.getCellValue("A1");
        });
        assertTrue(exception.getMessage().contains("Circular dependency detected"));
    }
    
    @Test
    void testOverwritingFormulaWithValue() {
        sheet.setCellValue("A1", 10);
        sheet.setCellValue("A2", "=A1");
        assertEquals(10, sheet.getCellValue("A2"));
        
        // Overwrite formula in A2
        sheet.setCellValue("A2", 25);
        assertEquals(25, sheet.getCellValue("A2"));
        
        // Change A1, A2 should not be affected anymore
        sheet.setCellValue("A1", 100);
        assertEquals(25, sheet.getCellValue("A2"));
    }
    
    @Test
    void testOverwritingValueWithFormula() {
        sheet.setCellValue("A1", 10);
        sheet.setCellValue("A2", 25);
        
        // A2 is now a formula
        sheet.setCellValue("A2", "=A1+5");
        assertEquals(15, sheet.getCellValue("A2"));

        // Change A1, A2 should be affected
        sheet.setCellValue("A1", 100);
        assertEquals(105, sheet.getCellValue("A2"));
    }
}


