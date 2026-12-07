public class Stack<StokHareketi>{
    private class Node {
        T veri;
        Node alt;

        Node(T veri){
            this.veri=veri;

        }
    }

    private Node tepe;

    public void push(T veri){
        Node yeni=new Node(veri);
        yeni.alt=tepe;
        tepe=yeni;
    }

    public T pop(){
        if (isEmpty()){
            return null;
        }

        return tepe.veri;
    }

    public boolean isEmpty(){
        return tepe == null;
    }
    

    
}
