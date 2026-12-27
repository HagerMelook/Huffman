public class Node {
    private String byteString;
    private int frequency;

    private Node left;
    private Node right;

    public Node(String byteString, int frequency, Node left, Node right) {
        this.byteString = byteString;
        this.frequency = frequency;
        this.left = left;
        this.right = right;
    }

    public String getByteString() {
        return byteString;
    }

    public int getFrequency() {
        return frequency;
    }

    public Node getLeft() {
        return left;
    }

    public void setByteString(String byteString) {
        this.byteString = byteString;
    }

    public void setFrequency(int frequency) {
        this.frequency = frequency;
    }

    public void setLeft(Node left) {
        this.left = left;
    }

    public void setRight(Node right) {
        this.right = right;
    }

    public Node getRight() {
        return right;
    }
}
