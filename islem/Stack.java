package islem;

public class Stack<T> {
    private class Node {
        T veri;
        Node alt;

        Node(T veri) {
            this.veri = veri;
        }
    }

    private Node tepe;

    public void push(T veri) {
        Node yeni = new Node(veri);
        yeni.alt = tepe;
        tepe = yeni;
    }

    public T pop() {
        if (isEmpty()) {
            return null;
        }
        T veri = tepe.veri;
        tepe = tepe.alt;
        return veri;
    }

    public T peek() {
        if (isEmpty()) {
            return null;
        }
        return tepe.veri;
    }

    public boolean isEmpty() {
        return tepe == null;
    }

    public int boyut() {
        int sayac = 0;
        Node gezici = tepe;
        while (gezici != null) {
            sayac++;
            gezici = gezici.alt;
        }
        return sayac;
    }
}

