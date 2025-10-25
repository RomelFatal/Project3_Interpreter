/**
 * UNIVERSITY OF FLORIDA
 * ---------------------------------------------------
 * COP 4020 - PROGRAMMING LANGUAGE CONCEPTS
 * FALL 2025
 * October 13, 2025,
 * Project_Part3 - The Interpreter
 * Written by: Romel Fatal and Yaroslav Voryk
 ********************************************************************* */

package plc.project;

// Packages needed for project to run properly
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.*;
import java.util.stream.Collectors;



/**
 * The Interpreter class is implemented to evaluate code while traversing the Abstract Syntax Tree (AST)
 * It uses the visitor patter to perform evaluation of the project's AST class, and it is also dynamic
 * */
public class Interpreter implements Ast.Visitor<Environment.PlcObject> {

    private Scope scope = new Scope(null);

    public Interpreter(Scope parent) {
        scope = new Scope(parent);
        scope.defineFunction("print", 1, args -> {
            System.out.println(args.get(0).getValue());
            return Environment.NIL;
        });
    }

    public Scope getScope() {
        return scope;
    }

//---------------------------------------- TEST PASSED: DEFAULT -----------------------------------------------


     //Part 1:
    @Override
    public Environment.PlcObject visit(Ast.Source ast) {
        for (Ast.Field field : ast.getFields()) {
            visit(field);
        }

        for (Ast.Method method : ast.getMethods()) {
            visit(method);
        }

        return scope.lookupFunction("main", 0).invoke(Collections.emptyList());


        //throw new UnsupportedOperationException(); //TODO
    }
//------------------------------------------ TEST PASSED ---------------------------------------------------


    // Part 2: Initial value, or NO value for field
    @Override
    public Environment.PlcObject visit(Ast.Field ast) {
        /** Determine the initial value of the field
         * if there is none, we will return no value
         */
        Environment.PlcObject value;
        if (ast.getValue().isPresent()) {
            value = visit(ast.getValue().get());
        } else {
            value = Environment.NIL;
        }

        scope.defineVariable(ast.getName(), false, value);
        return Environment.NIL;


        //throw new UnsupportedOperationException(); //TODO
    }
//----------------------------------- TEST PASSED ---------------------------------------------------------


    // Part 3:
    @Override
    public Environment.PlcObject visit(Ast.Method ast) {
        // Define a function in the current scope of the method
        scope.defineFunction(ast.getName(), ast.getParameters().size(), args -> {
            // Make a backup of the current function scope
            // Scope lastScope = scope;

            try {
                //scope = new Scope(lastScope);
                scope = new Scope(scope);

                for (int i = 0; i < ast.getParameters().size(); i++) {
                    String parameterName = ast.getParameters().get(i);
                    Environment.PlcObject argValue = args.get(i);
                    scope.defineVariable(parameterName, false, argValue);
                }

                // Go through each statement in the body and execute them
                for (Ast.Statement statement : ast.getStatements()) {
                    visit(statement);
                }
            } catch (Return retValue) {
                    return retValue.value;
            } finally {
                scope = scope.getParent();
            }
            return Environment.NIL;
        });

        return Environment.NIL;


        //throw new UnsupportedOperationException(); //TODO
    }
//----------------------------------- TEST PASSED ---------------------------------------------------------


    // Part 4:
    @Override
    public Environment.PlcObject visit(Ast.Statement.Expression ast) {
        // Evaluate the expression
        visit(ast.getExpression());
        return Environment.NIL;


        //throw new UnsupportedOperationException(); //TODO
    }
//----------------------------------- TEST PASSED ---------------------------------------------------------


    // Part 5:
    @Override
    public Environment.PlcObject visit(Ast.Statement.Declaration ast) {
        // Determine the initial value of the variable from the declaration
        // Evaluate the initializer if it is provided, otherwise
        // return the NIL value from the Environmment object
        Environment.PlcObject value;
        if (ast.getValue().isPresent()) {
            value = visit(ast.getValue().get());
        } else {
            value = Environment.NIL;
        }

        scope.defineVariable(ast.getName(), false, value);
        return Environment.NIL;


        //throw new UnsupportedOperationException(); //TODO
    }
//----------------------------------- TEST PASSED ---------------------------------------------------------


    // Part 6:
    @Override
    public Environment.PlcObject visit(Ast.Statement.Assignment ast) {
        // Define the receiver that accesses the expression
        Ast.Expression receiver = ast.getReceiver();

            // Determine if the receiver is part of the access expression
            if (receiver instanceof Ast.Expression.Access access) {
                Optional<Ast.Expression> receiverOpt = access.getReceiver();

                // Check if the access actual has a receiver to be assigned a field
                if (receiverOpt.isPresent()) {
                    Environment.PlcObject objReceived = visit(receiverOpt.get());
                    // Evaluate the field received
                    objReceived.setField(access.getName(), visit(ast.getValue()));
                } else {
                    // Search the variable in the current assignment scope
                    // and assign the value evaluated to the variable
                    Environment.Variable variable = scope.lookupVariable(access.getName());
                    variable.setValue(visit(ast.getValue()));
                }
            }

            // Return NIL value from the Environment object
            return Environment.NIL;


        //throw new UnsupportedOperationException(); //TODO
    }
//----------------------------------- TEST PASSED ---------------------------------------------------------


    // Part 7:
    @Override
    public Environment.PlcObject visit(Ast.Statement.If ast) {
        // Evaluate the ('if') conditional expression
        // to determine which statement (true or false) is executed
        Environment.PlcObject conditionResult = visit(ast.getCondition());

        // Ensure the evaluated condition is a Boolean type
        if (requireType(Boolean.class, conditionResult) != null) {
            // Define a new scope to evaluate the variable within this 'if' statement code block
            try {
                scope = new Scope(scope);

                boolean condition = (Boolean) conditionResult.getValue();

                // Execute the correct ('if' - true or false) block based on the condition result
                if (condition) {
                    ast.getThenStatements().forEach(this::visit);
                } else {
                    ast.getElseStatements().forEach(this::visit);
                }
            } finally {
                // Restore the previous scope to avoid scope leaks
                scope = scope.getParent();
            }
        }

        // Return NIL value from the Environment object
        return Environment.NIL;


        //throw new UnsupportedOperationException(); //TODO
    }
//------------------------------------------ TEST PASSED ---------------------------------------------------


    // Part 8:
    @Override
    public Environment.PlcObject visit(Ast.Statement.For ast) {
        // Execute the initialization statement once (if it exists)
        visit(ast.getInitialization());

        // Continue looping while the condition is true
        while (requireType(Boolean.class, visit(ast.getCondition()))) {
            try {
                // Create a new scope for the loop body
                scope = new Scope(scope);

                // Execute each statement in the loop body
                for (Ast.Statement statement : ast.getStatements()) {
                    visit(statement);
                }
            } finally {
                // Restore the previous scope
                scope = scope.getParent();
            }

            // Execute the increment statement after the loop body
            visit(ast.getIncrement());
        }

        // Return NIL value from the Environment object
        return Environment.NIL;
    }
//------------------------------------------ TEST PASSED ---------------------------------------------------


    // Part 9:
    @Override
    public Environment.PlcObject visit(Ast.Statement.While ast) {
        // When the condition is true, continue looping through the statement block
        while (requireType(Boolean.class, visit(ast.getCondition()))) {
            // The current scope block
            Scope lastScope = scope;
            scope = new Scope(scope);

            try {
                // Execute each one of the statement inside the loop body
                for (Ast.Statement statement : ast.getStatements()) {
                    visit(statement);
                }
            } finally {
                // Restore the previous
                scope = lastScope;
            }
        }

        // Return NIL value from the Environment object
        return Environment.NIL;


        //throw new UnsupportedOperationException(); //TODO
    }
//------------------------------------------ TEST PASSED ---------------------------------------------------


    // Part 10:
    @Override
    public Environment.PlcObject visit(Ast.Statement.Return ast) {
        // Get the result value of the evaluated expression
        // and throw a return exception
        Environment.PlcObject valueReturn = visit(ast.getValue());
        throw new Return(valueReturn);


        //throw new UnsupportedOperationException(); //TODO
    }
//------------------------------------------ TEST PASSED ---------------------------------------------------


    // Part 11:
    @Override
    public Environment.PlcObject visit(Ast.Expression.Literal ast) {
        // Determine if the literal object is null or not
        // If it is null, return the NIL object
        // otherwise, use the value in the Environment PlcObject
        if (ast.getLiteral() == null) {
            return Environment.NIL;
        }

        // Use the value in the Environment
        return Environment.create(ast.getLiteral());


        //throw new UnsupportedOperationException(); //TODO
    }
//------------------------------------------ TEST PASSED ---------------------------------------------------


    // Part 12:
    @Override
    public Environment.PlcObject visit(Ast.Expression.Group ast) {
        // Evaluate the expression group from the inner expression
        return visit(ast.getExpression());


        //throw new UnsupportedOperationException(); //TODO
    }
//------------------------------------------ TEST PASSED ---------------------------------------------------


    // Part 13:
    @Override
    public Environment.PlcObject visit(Ast.Expression.Binary ast) {
        String operator = ast.getOperator();

        // Handle AND operator with short-circuit evaluation
        if (operator.equals("AND")) {
            Environment.PlcObject left = visit(ast.getLeft());
            Boolean leftValue = requireType(Boolean.class, left);
            if (!leftValue) {
                return Environment.create(false);
            }
            Environment.PlcObject right = visit(ast.getRight());
            Boolean rightValue = requireType(Boolean.class, right);
            return Environment.create(rightValue);
        }

        // Handle OR operator with short-circuit evaluation
        if (operator.equals("OR")) {
            Environment.PlcObject left = visit(ast.getLeft());
            Boolean leftValue = requireType(Boolean.class, left);
            if (leftValue) {
                return Environment.create(true);
            }
            Environment.PlcObject right = visit(ast.getRight());
            Boolean rightValue = requireType(Boolean.class, right);
            return Environment.create(rightValue);
        }

        // Evaluate both operands for all other operators
        Environment.PlcObject left = visit(ast.getLeft());
        Environment.PlcObject right = visit(ast.getRight());

        // Handle comparison operators: <, <=, >, >=
        if (operator.equals("<") || operator.equals("<=") || operator.equals(">") || operator.equals(">=")) {
            Comparable<?> leftComp = requireType(Comparable.class, left);
            Object rightValue = right.getValue();
            
            // Ensure right operand is the same type as left operand
            if (!leftComp.getClass().equals(rightValue.getClass())) {
                throw new RuntimeException("Expected type " + leftComp.getClass().getName() + 
                                         ", received " + rightValue.getClass().getName() + ".");
            }

            @SuppressWarnings("unchecked")
            int comparison = ((Comparable<Object>) leftComp).compareTo(rightValue);
            
            switch (operator) {
                case "<":
                    return Environment.create(comparison < 0);
                case "<=":
                    return Environment.create(comparison <= 0);
                case ">":
                    return Environment.create(comparison > 0);
                case ">=":
                    return Environment.create(comparison >= 0);
            }
        }

        // Handle equality operators: ==, !=
        if (operator.equals("==")) {
            return Environment.create(Objects.equals(left.getValue(), right.getValue()));
        }
        if (operator.equals("!=")) {
            return Environment.create(!Objects.equals(left.getValue(), right.getValue()));
        }

        // Handle addition/concatenation operator: +
        if (operator.equals("+")) {
            // If either operand is a String, concatenate
            if (left.getValue() instanceof String || right.getValue() instanceof String) {
                return Environment.create(left.getValue().toString() + right.getValue().toString());
            }
            // If left is BigInteger, right must also be BigInteger
            if (left.getValue() instanceof BigInteger) {
                BigInteger leftInt = requireType(BigInteger.class, left);
                BigInteger rightInt = requireType(BigInteger.class, right);
                return Environment.create(leftInt.add(rightInt));
            }
            // If left is BigDecimal, right must also be BigDecimal
            if (left.getValue() instanceof BigDecimal) {
                BigDecimal leftDec = requireType(BigDecimal.class, left);
                BigDecimal rightDec = requireType(BigDecimal.class, right);
                return Environment.create(leftDec.add(rightDec));
            }
            throw new RuntimeException("Invalid operand types for +");
        }

        // Handle subtraction operator: -
        if (operator.equals("-")) {
            if (left.getValue() instanceof BigInteger) {
                BigInteger leftInt = requireType(BigInteger.class, left);
                BigInteger rightInt = requireType(BigInteger.class, right);
                return Environment.create(leftInt.subtract(rightInt));
            }
            if (left.getValue() instanceof BigDecimal) {
                BigDecimal leftDec = requireType(BigDecimal.class, left);
                BigDecimal rightDec = requireType(BigDecimal.class, right);
                return Environment.create(leftDec.subtract(rightDec));
            }
            throw new RuntimeException("Invalid operand types for -");
        }

        // Handle multiplication operator: *
        if (operator.equals("*")) {
            if (left.getValue() instanceof BigInteger) {
                BigInteger leftInt = requireType(BigInteger.class, left);
                BigInteger rightInt = requireType(BigInteger.class, right);
                return Environment.create(leftInt.multiply(rightInt));
            }
            if (left.getValue() instanceof BigDecimal) {
                BigDecimal leftDec = requireType(BigDecimal.class, left);
                BigDecimal rightDec = requireType(BigDecimal.class, right);
                return Environment.create(leftDec.multiply(rightDec));
            }
            throw new RuntimeException("Invalid operand types for *");
        }

        // Handle division operator: /
        if (operator.equals("/")) {
            if (left.getValue() instanceof BigInteger) {
                BigInteger leftInt = requireType(BigInteger.class, left);
                BigInteger rightInt = requireType(BigInteger.class, right);
                // Check for division by zero
                if (rightInt.equals(BigInteger.ZERO)) {
                    throw new RuntimeException("Division by zero");
                }
                return Environment.create(leftInt.divide(rightInt));
            }
            if (left.getValue() instanceof BigDecimal) {
                BigDecimal leftDec = requireType(BigDecimal.class, left);
                BigDecimal rightDec = requireType(BigDecimal.class, right);
                // Check for division by zero
                if (rightDec.equals(BigDecimal.ZERO)) {
                    throw new RuntimeException("Division by zero");
                }
                return Environment.create(leftDec.divide(rightDec, java.math.RoundingMode.HALF_EVEN));
            }
            throw new RuntimeException("Invalid operand types for /");
        }

        throw new RuntimeException("Unknown operator: " + operator);
    }
//------------------------------------------ TEST PASSED ---------------------------------------------------


    // Part 14:
    @Override
    public Environment.PlcObject visit(Ast.Expression.Access ast) {
        // Determine if the expression received a field object
        // and evaluate the field object received from the expression
        if (ast.getReceiver().isPresent()) {
            Environment.PlcObject receiver = visit(ast.getReceiver().get());

            return receiver.getField(ast.getName()).getValue();
        }

        // Search the variable in the current assignment scope
        // and return the value evaluated from the expression
        return scope.lookupVariable(ast.getName()).getValue();


        //throw new UnsupportedOperationException(); //TODO
    }
//------------------------------------------ TEST PASSED ---------------------------------------------------


    // Part 15:
    @Override
    public Environment.PlcObject visit(Ast.Expression.Function ast) {
        // Evaluate expressions from each argument expression
        // and define a collection list to hold the evaluated argument expressions
        List<Environment.PlcObject> arguments = ast.getArguments().stream()
                .map(this::visit)
                .collect(Collectors.toList());

        // Find which type of function being evaluated
            // Standalone (function with no receiver object)
            // Method (function with object receiver)
        if (ast.getReceiver().isEmpty()) {
            // When the function is empty, we know that is a standalone function call
            Environment.Function function = scope.lookupFunction(ast.getName(), ast.getArguments().size());
            return function.invoke(arguments);
        }

        // When the function is not empty, we know that is a method call
        Environment.PlcObject receiver = visit(ast.getReceiver().get());
        return receiver.callMethod(ast.getName(), arguments);


        //throw new UnsupportedOperationException(); //TODO
    }
//----------------------------- TEST PASSED: IMPLEMENTATION ENDS HERE -----------------------------------------


    /**
     * Helper function to ensure an object is of the appropriate type.
     */
    private static <T> T requireType(Class<T> type, Environment.PlcObject object) {
        if (type.isInstance(object.getValue())) {
            return type.cast(object.getValue());
        } else {
            throw new RuntimeException("Expected type " + type.getName() + ", received " + object.getValue().getClass().getName() + ".");
        }
    }

    /**
     * Exception class for returning values.
     */
    private static class Return extends RuntimeException {
        private final Environment.PlcObject value;

        private Return(Environment.PlcObject value) {
            this.value = value;
        }
    }

}
