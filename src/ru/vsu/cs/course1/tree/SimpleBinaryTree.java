package ru.vsu.cs.course1.tree;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Реализация простейшего бинарного дерева
 */
public class SimpleBinaryTree<T> implements BinaryTree<T> {

    protected class SimpleTreeNode implements BinaryTree.TreeNode<T> {
        public T value;
        public SimpleTreeNode left;
        public SimpleTreeNode right;

        public SimpleTreeNode(T value, SimpleTreeNode left, SimpleTreeNode right) {
            this.value = value;
            this.left = left;
            this.right = right;
        }

        public SimpleTreeNode(T value) {
            this(value, null, null);
        }

        @Override
        public T getValue() {
            return value;
        }

        @Override
        public TreeNode<T> getLeft() {
            return left;
        }

        @Override
        public TreeNode<T> getRight() {
            return right;
        }
    }

    protected SimpleTreeNode root = null;

    protected Function<String, T> fromStrFunc;
    protected Function<T, String> toStrFunc;

    public SimpleBinaryTree(Function<String, T> fromStrFunc, Function<T, String> toStrFunc) {
        this.fromStrFunc = fromStrFunc;
        this.toStrFunc = toStrFunc;
    }

    public SimpleBinaryTree(Function<String, T> fromStrFunc) {
        this(fromStrFunc, Object::toString);
    }

    public SimpleBinaryTree() {
        this(null);
    }

    @Override
    public TreeNode<T> getRoot() {
        return root;
    }

    public void clear() {
        root = null;
    }

    private T fromStr(String s) throws Exception {
        s = s.trim();
        if (s.length() > 0 && s.charAt(0) == '"') {
            s = s.substring(1);
        }
        if (s.length() > 0 && s.charAt(s.length() - 1) == '"') {
            s = s.substring(0, s.length() - 1);
        }
        if (fromStrFunc == null) {
            throw new Exception("Не определена функция конвертации строки в T");
        }
        return fromStrFunc.apply(s);
    }

    private static class IndexWrapper {
        public int index = 0;
    }

    private void skipSpaces(String bracketStr, IndexWrapper iw) {
        while (iw.index < bracketStr.length() && Character.isWhitespace(bracketStr.charAt(iw.index))) {
            iw.index++;
        }
    }

    private T readValue(String bracketStr, IndexWrapper iw) throws Exception {
        // пропуcкаем возможные пробелы
        skipSpaces(bracketStr, iw);
        if (iw.index >= bracketStr.length()) {
            return null;
        }
        int from = iw.index;
        boolean quote = bracketStr.charAt(iw.index) == '"';
        if (quote) {
            iw.index++;
        }
        while (iw.index < bracketStr.length() && (
                quote && bracketStr.charAt(iw.index) != '"' ||
                        !quote && !Character.isWhitespace(bracketStr.charAt(iw.index)) && "(),".indexOf(bracketStr.charAt(iw.index)) < 0
        )) {
            iw.index++;
        }
        if (quote && bracketStr.charAt(iw.index) == '"') {
            iw.index++;
        }
        String valueStr = bracketStr.substring(from, iw.index);
        T value = fromStr(valueStr);
        skipSpaces(bracketStr, iw);
        return value;
    }

    private SimpleTreeNode fromBracketStr(String bracketStr, IndexWrapper iw) throws Exception {
        T parentValue = readValue(bracketStr, iw);
        SimpleTreeNode parentNode = new SimpleTreeNode(parentValue);
        if (bracketStr.charAt(iw.index) == '(') {
            iw.index++;
            skipSpaces(bracketStr, iw);
            if (bracketStr.charAt(iw.index) != ',') {
                parentNode.left = fromBracketStr(bracketStr, iw);
                skipSpaces(bracketStr, iw);
            }
            if (bracketStr.charAt(iw.index) == ',') {
                iw.index++;
                skipSpaces(bracketStr, iw);
            }
            if (bracketStr.charAt(iw.index) != ')') {
                parentNode.right = fromBracketStr(bracketStr, iw);
                skipSpaces(bracketStr, iw);
            }
            if (bracketStr.charAt(iw.index) != ')') {
                throw new Exception(String.format("Ожидалось ')' [%d]", iw.index));
            }
            iw.index++;
        }

        return parentNode;
    }

    public void fromBracketNotation(String bracketStr) throws Exception {
        IndexWrapper iw = new IndexWrapper();
        SimpleTreeNode root = fromBracketStr(bracketStr, iw);
        if (iw.index < bracketStr.length()) {
            throw new Exception(String.format("Ожидался конец строки [%d]", iw.index));
        }
        this.root = root;
    }

    // =========================================================================
    // Доп. логика
    // =========================================================================

    /**
     * Класс для представления пары одинаковых поддеревьев (их корневых узлов).
     */
    public static class TreeNodePair<T> {
        private final BinaryTree.TreeNode<T> first;
        private final BinaryTree.TreeNode<T> second;

        public TreeNodePair(BinaryTree.TreeNode<T> first, BinaryTree.TreeNode<T> second) {
            this.first = first;
            this.second = second;
        }

        public BinaryTree.TreeNode<T> getFirst() {
            return first;
        }

        public BinaryTree.TreeNode<T> getSecond() {
            return second;
        }
    }

    /**
     * Находит все пары одинаковых (по структуре и значениям) поддеревьев в дереве.
     * Метод работает для любого дерева, реализующего интерфейс BinaryTree.
     *
     * @param tree Двоичное дерево
     * @param <T>  Тип хранимых данных
     * @return Список пар корневых узлов идентичных поддеревьев
     */
    public static <T> List<TreeNodePair<T>> findIdenticalSubtrees(BinaryTree<T> tree) {
        List<TreeNodePair<T>> result = new ArrayList<>();
        if (tree == null || tree.getRoot() == null) {
            return result;
        }

        Map<BinaryTree.TreeNode<T>, Integer> sizeMap = new HashMap<>();
        Map<Integer, List<BinaryTree.TreeNode<T>>> nodesBySize = new HashMap<>();

        // Собираем размеры всех поддеревьев
        computeSizesAndCollect(tree.getRoot(), sizeMap, nodesBySize);

        // Проверяем на совпадение только поддеревья одинакового размера
        for (Map.Entry<Integer, List<BinaryTree.TreeNode<T>>> entry : nodesBySize.entrySet()) {
            List<BinaryTree.TreeNode<T>> nodes = entry.getValue();
            int n = nodes.size();
            if (n < 2) {
                continue;
            }
            // Сравниваем каждую пару внутри группы
            for (int i = 0; i < n; i++) {
                for (int j = i + 1; j < n; j++) {
                    BinaryTree.TreeNode<T> node1 = nodes.get(i);
                    BinaryTree.TreeNode<T> node2 = nodes.get(j);
                    if (areIdentical(node1, node2)) {
                        result.add(new TreeNodePair<>(node1, node2));
                    }
                }
            }
        }

        return result;
    }

    /**
     * Рекурсивный обход для подсчета количества узлов в каждом поддереве.
     */
    private static <T> int computeSizesAndCollect(
            BinaryTree.TreeNode<T> node,
            Map<BinaryTree.TreeNode<T>, Integer> sizeMap,
            Map<Integer, List<BinaryTree.TreeNode<T>>> nodesBySize) {
        if (node == null) {
            return 0;
        }
        int leftSize = computeSizesAndCollect(node.getLeft(), sizeMap, nodesBySize);
        int rightSize = computeSizesAndCollect(node.getRight(), sizeMap, nodesBySize);
        int totalSize = 1 + leftSize + rightSize;

        sizeMap.put(node, totalSize);
        nodesBySize.computeIfAbsent(totalSize, k -> new ArrayList<>()).add(node);

        return totalSize;
    }

    /**
     * Рекурсивная проверка эквивалентности двух поддеревьев.
     */
    private static <T> boolean areIdentical(BinaryTree.TreeNode<T> n1, BinaryTree.TreeNode<T> n2) {
        if (n1 == null && n2 == null) {
            return true;
        }
        if (n1 == null || n2 == null) {
            return false;
        }
        if (n1.getValue() == null) {
            if (n2.getValue() != null) {
                return false;
            }
        } else if (!n1.getValue().equals(n2.getValue())) {
            return false;
        }
        return areIdentical(n1.getLeft(), n2.getLeft()) && areIdentical(n1.getRight(), n2.getRight());
    }
}