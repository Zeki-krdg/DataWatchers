package arama;

import java.util.ArrayList;
import java.util.List;

// Urunleri ada gore (String key) tutan generic BST
public class BST<T> {

    private class Node {
        String key;
        List<T> veriler;
        Node sol, sag;

        Node(String key, T veri) {
            this.key = key;
            this.veriler = new ArrayList<>();
            this.veriler.add(veri);
        }
    }

    private Node kok;

    public void ekle(String key, T veri) {
        if (key == null) return;
        kok = ekleRec(kok, key.trim(), veri);
    }

    private Node ekleRec(Node n, String key, T veri) {
        if (n == null) return new Node(key, veri);

        int cmp = key.compareToIgnoreCase(n.key);
        if (cmp < 0) n.sol = ekleRec(n.sol, key, veri);
        else if (cmp > 0) n.sag = ekleRec(n.sag, key, veri);
        else n.veriler.add(veri); // ayni isimde urun varsa listeye ekle

        return n;
    }

    // Menu.java'nin cagirdigi tam eslesme arama
    public List<T> araHepsi(String key) {
        Node temp = kok;
        while (temp != null) {
            int cmp = key.trim().compareToIgnoreCase(temp.key);
            if (cmp == 0) return new ArrayList<>(temp.veriler);
            if (cmp < 0) temp = temp.sol;
            else temp = temp.sag;
        }
        return new ArrayList<>();
    }

    // Menu.java'nin cagirdigi sirali listeleme (Inorder)
    public List<T> siraliListele() {
        List<T> liste = new ArrayList<>();
        inorderRec(kok, liste);
        return liste;
    }

    private void inorderRec(Node n, List<T> liste) {
        if (n == null) return;
        inorderRec(n.sol, liste);
        liste.addAll(n.veriler);
        inorderRec(n.sag, liste);
    }
}
