public class Queue<StokHareketi> { 

    private class Node {
        T veri; 
        Node sonraki; 

        Node(T veri) { 
            this.veri = veri; 
        } 
    } 

    private Node on; 
    private Node arka; 

    public void enqueue(T veri) { 
        Node yeni = new Node(veri); 
        if (isEmpty()) { 
            on = yeni; 
            arka = yeni; 
        } else { 
            arka.sonraki = yeni; 
            arka = yeni; 
        } 
    } 

    public T dequeue() { 
        if (isEmpty()) { 
            throw new RuntimeException("Queue bos: islenecek siparis yok");
        } 
        T veri = on.veri; 
        on = on.sonraki; 
        if (on == null) { 
            arka = null; 
        } 
        return veri; 
    } 

    public T peek() { 
        if (isEmpty()) {
            return null; 
        } 
        return on.veri; 
    } 

    public boolean isEmpty() { 
        return on == null; 
    } 
}
