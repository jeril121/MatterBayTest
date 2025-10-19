package com.spreadsheet;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Represents a simple spreadsheet application.
 * It allows setting values and formulas in cells and can evaluate them.
 */
public class SpreadSheet {

    // Inner class to represent a single cell in the spreadsheet.
    private static class Cell {
        private Object value; // Can be an Integer or a String formula
        private int cachedValue = 0; // Cached result of a formula
        private boolean isFormula = false;
        private boolean isDirty = true; // Needs recalculation if true

        public Cell(Object value) {
            setValue(value);
        }

        public Object getValue() {
            return value;
        }

        /**
         * Sets the value of the cell. If the value is a string starting with '=',
         * it's treated as a formula.
         * @param value The value or formula for the cell.
         */
        public void setValue(Object value) {
            this.value = value;
            this.isFormula = (value instanceof String && ((String) value).startsWith("="));
            this.isDirty = true; // Mark as dirty whenever the value changes.
        }
    }

    private final Map<String, Cell> cells = new HashMap<>();
    private final Map<String, Set<String>> dependencyGraph = new HashMap<>(); // Tracks which cells depend on a given cell
    private final Map<String, Set<String>> reverseDependencyGraph = new HashMap<>(); // Tracks dependencies of a cell

    /**
     * Sets the value or formula for a specific cell.
     *
     * @param cellId The ID of the cell (e.g., "A1").
     * @param value  The value (e.g., 13) or formula (e.g., "=A1+A2").
     */
    public void setCellValue(String cellId, Object value) {
        if (cellId == null || cellId.trim().isEmpty()) {
            throw new IllegalArgumentException("Cell ID cannot be null or empty.");
        }

        // Clean up old dependencies for this cell if it was a formula
        removeDependencies(cellId);

        Cell cell = cells.computeIfAbsent(cellId, k -> new Cell(value));
        cell.setValue(value);

        if (cell.isFormula) {
            parseAndAddDependencies(cellId, (String) cell.getValue());
        }

        // After updating, invalidate dependent cells
        invalidateDependents(cellId);
    }


    /**
     * Retrieves and calculates the value of a specific cell.
     *
     * @param cellId The ID of the cell (e.g., "A1").
     * @return The integer value of the cell.
     */
    public int getCellValue(String cellId) {
        return evaluateCell(cellId, new HashSet<>());
    }

    /**
     * Recursively evaluates the value of a cell.
     * Detects circular dependencies and handles literal numbers in formulas.
     *
     * @param cellId      The ID of the cell to evaluate.
     * @param visited     A set of cell IDs currently in the evaluation stack to detect cycles.
     * @return The calculated integer value of the cell.
     */
    private int evaluateCell(String cellId, Set<String> visited) {
        Cell cell = cells.get(cellId);
        if (cell == null) {
            return 0; // Treat non-existent cells as 0
        }

        if (!cell.isDirty) {
             if (cell.isFormula) {
                return cell.cachedValue;
            } else if (cell.getValue() instanceof Integer) {
                return (Integer) cell.getValue();
            } else {
                return 0;
            }
        }

        if (visited.contains(cellId)) {
            throw new IllegalStateException("Circular dependency detected involving cell " + cellId);
        }

        if (cell.isFormula) {
            visited.add(cellId);

            String formula = ((String) cell.getValue()).substring(1);
            String[] parts = formula.split("\\+");
            int sum = 0;

            // *** START OF THE FIX ***
            for (String part : parts) {
                String trimmedPart = part.trim();
                try {
                    // First, try to parse the part as a literal number
                    sum += Integer.parseInt(trimmedPart);
                } catch (NumberFormatException e) {
                    // If it's not a number, it must be a cell reference
                    sum += evaluateCell(trimmedPart, visited);
                }
            }
            // *** END OF THE FIX ***

            cell.cachedValue = sum;
            cell.isDirty = false;
            visited.remove(cellId);
            return sum;
        }

        if (cell.getValue() instanceof Integer) {
            cell.isDirty = false;
            return (Integer) cell.getValue();
        }

        return 0;
    }

    /**
     * Parses a formula to establish dependencies between cells.
     *
     * @param cellId  The ID of the cell containing the formula.
     * @param formula The formula string (e.g., "=A1+A2").
     */
    private void parseAndAddDependencies(String cellId, String formula) {
        String expression = formula.substring(1);
        String[] parts = expression.split("\\+");
        for (String part : parts) {
            String dependencyId = part.trim();
            dependencyGraph.computeIfAbsent(dependencyId, k -> new HashSet<>()).add(cellId);
            reverseDependencyGraph.computeIfAbsent(cellId, k-> new HashSet<>()).add(dependencyId);
        }
    }

    /**
     * Removes the dependencies associated with a cell. Called before setting a new value.
     * @param cellId The cell to remove dependencies for.
     */
    private void removeDependencies(String cellId) {
        Set<String> dependencies = reverseDependencyGraph.get(cellId);
        if (dependencies != null) {
            for (String dependencyId : dependencies) {
                Set<String> dependents = dependencyGraph.get(dependencyId);
                if (dependents != null) {
                    dependents.remove(cellId);
                }
            }
        }
        reverseDependencyGraph.remove(cellId);
    }


    /**
     * Marks all cells that depend on the given cellId as dirty, so they are
     * recalculated on the next getCellValue call.
     *
     * @param cellId The cell that has been updated.
     */
    private void invalidateDependents(String cellId) {
        // Use a Consumer to allow for recursive lambda call
        Consumer<String> invalidate = new Consumer<String>() {
            @Override
            public void accept(String currentCellId) {
                Set<String> dependents = dependencyGraph.get(currentCellId);
                if (dependents != null) {
                    for (String dependentId : dependents) {
                        Cell dependentCell = cells.get(dependentId);
                        if (dependentCell != null && !dependentCell.isDirty) {
                            dependentCell.isDirty = true;
                            // Recursively invalidate cells that depend on this one
                            accept(dependentId);
                        }
                    }
                }
            }
        };
        invalidate.accept(cellId);
    }
}

