# 🏥 EczaDepo Pro — DataWatchers Ecza Deposu Stok Yönetim Sistemi

> **Proje Kodu:** VY-022  
> **Ders:** Veri Yapıları — Güz 2026  
> **Takım:** DataWatchers  
> **Depo:** [github.com/Zeki-krdg/DataWatchers](https://github.com/Zeki-krdg/DataWatchers)

## 📝 Kısa Tanım

Birden fazla ecza deposundaki ilaçların stok giriş/çıkış, atomik transfer, kritik stok uyarısı, arama, sıralama, miad (FEFO), soğuk zincir ve karantina işlemlerini **sıfırdan yazılmış temel veri yapıları** (Hash Table, Bağlı Liste, Stack, Queue, Min-Heap, BST, AVL, Merge Sort ve Graf BFS) kullanarak yöneten saf Java 17+ uygulamasıdır. Hem **ANSI renkli konsol menüsü** hem de yerleşik Java HTTP sunucusu (`web/Sunucu.java`) üzerinden **EczaDepo Pro web arayüzü** aynı CSV dosyalarına canlı bağlı çalışır.

---

## 👥 Ekip Üyeleri

| # | Ad Soyad | Öğrenci No | GitHub | Rol |
|---|----------|------------|--------|-----|
| 1 | **Muhammed Zeki Karadağ** | 02240201162 | [@Zeki-krdg](https://github.com/Zeki-krdg) | Ekip Koordinatörü — Çekirdek model & veri katmanı - menü arayüzü|
| 2 | **Avaşin Adar Bayram** | 02240201207 | [@adarbayram](https://github.com/adarbayram) | Depo yönetimi,  test & dokümantasyon |
| 3 | **Muzaffer Kalay** | 02240201174 | [@muzafferKalay](https://github.com/muzafferKalay) | Stok işlemleri (Stack, Queue, Heap) |
| 4 | **Fırat Yağan** | 02240201150 | [@firatyagan](https://github.com/firatyagan) | Arama, sıralama & raporlama |

---

## 🛠️ Kullanılan Teknoloji

| Öğe | Seçim |
|-----|-------|
| Dil | Java 17+ (sıfır harici kütüphane) |
| Konsol Arayüzü | ANSI renkli CLI — `main/Main.java` & `main/Menu.java` |
| Web Arayüzü | Yerleşik `com.sun.net.httpserver.HttpServer` (`web/Sunucu.java`) + modern panel (`web/index.html`) |
| Kimlik Doğrulama | 11 haneli TC Kimlik + tuzlanmış SHA-256 parola özeti (`model/Kullanici.java`) + `HttpOnly` çerez |
| Veri Saklama | UTF-8 CSV dosyaları (`data/` klasörü) |
| Derleme & Test | `javac` (IDE bağımsız) + sıfır bağımlılıklı birim testleri (`test/`) |
| Sürüm Kontrolü | Git + GitHub |

---

## 🎯 Temel İşlevler ve Kullanılan Veri Yapıları

Aşağıdaki tablo her işlevi, o işlev için seçilen veri yapısını ve tercih gerekçesini özetler.

| # | İşlev | Veri Yapısı | Neden Bu Yapı? |
|---|-------|-------------|----------------|
| 1 | **Ürün ekleme / silme / güncelleme** | **Hash Table** (anahtar: `urunId`) | Ürüne ID ile erişim **O(1)** ortalama sürede gerçekleşir; binlerce ürün arasında doğrudan erişim gerektiğinde en verimli yapıdır. |
| 2 | **Depodaki ürünleri tutma** | **Bağlı Liste** (Linked List) | Deponun ürün listesi sık sık baştan/aradan ekleme-çıkarma yapılır; bağlı liste bu işlemleri **O(1)** düğüm referansıyla yapar, dizi kaydırmaya gerek kalmaz. |
| 3 | **Stok giriş / çıkış kaydı** | **Stack** (LIFO) | Son yapılan işlemi geri almak (undo) için doğal yapıdır; en son eklenen hareket en önce geri alınır. |
| 4 | **Sipariş / talep işleme** | **Queue** (FIFO) | Siparişler gelme sırasına göre işlenmelidir; kuyruk ilk gelen-ilk çıkar prensibiyle adaleti sağlar. |
| 5 | **Kritik stok uyarısı** | **Min-Heap** (öncelik kuyruğu) | Stok adedi en düşük ürünü **O(1)**'de almak, yeni ürün eklemek **O(log n)**'de yapılabilir; sürekli sıralı liste tutmaktan çok daha verimlidir. |
| 6 | **Ürün arama (ada / fiyata göre)** | **BST / AVL Ağacı** | Sıralı veri üzerinde arama, minimum/maksimum bulma **O(log n)** sürede yapılır. AVL dengeleme sayesinde en kötü durum da logaritmik kalır. |
| 7 | **Sıralama** | **Merge Sort / Quick Sort** | Karşılaştırmalı sıralama algoritmaları arasında **O(n log n)** ortalama performans sunar; kendi yazımımız olarak uygulanacaktır. |
| 8 | **Depolar arası mesafe / rota** | **Graf** (komşuluk listesi) | Depolar düğüm, aralarındaki bağlantılar kenar olarak modellenir; en kısa yol veya bağlantı kontrolü graf algoritmaları ile doğal şekilde çözülür. |
| 9 | **Veri kalıcılığı (dosya I/O)** | **CSV dosyaları** | Hafif, okunabilir, ek kütüphane gerektirmez; küçük-orta ölçekli projeler için yeterlidir. |

---

## 🏗️ Klasör Yapısı

```
DataWatchers/
├── README.md                     # Bu dosya
├── docs/                         # Kod notları ve tanıtım videoları
│
├── model/                        # Varlık (entity) sınıfları
│   ├── Urun.java
│   ├── Depo.java
│   ├── StokHareketi.java
│   └── Kullanici.java
│
├── veri/                         # Veri erişim katmanı
│   ├── HashTable.java            # O(1) Separate Chaining & Rehash
│   └── DosyaYoneticisi.java      # UTF-8 CSV kalıcılık katmanı
│
├── depo/                         # Depo yönetim katmanı
│   ├── DepoYonetimi.java         # Tek yönlü bağlı liste ile depo ürünleri
│   └── Graf.java                 # Komşuluk listesi & BFS en kısa rota
│
├── islem/                        # Stok işlem katmanı
│   ├── Stack.java                # LIFO geri alma (Undo)
│   ├── Queue.java                # FIFO sipariş kuyruğu
│   └── Heap.java                 # Min-Heap kritik stok önceliklendirme
│
├── arama/                        # Arama & sıralama katmanı
│   ├── BST.java                  # İkili arama ağacı (ada göre)
│   ├── AVL.java                  # Dengeli ağaç (fiyat aralığı)
│   └── Siralama.java             # Kararlı Merge Sort (fiyata göre)
│
├── main/                         # Konsol uygulaması
│   ├── Main.java
│   ├── Menu.java
│   └── Renk.java
│
├── web/                          # Yerleşik HTTP sunucusu ve EczaDepo Pro arayüzü
│   ├── Sunucu.java
│   └── index.html
│
├── test/                         # Birim testleri (sıfır harici bağımlılık)
│   ├── HashTableTest.java
│   ├── StackTest.java
│   ├── QueueTest.java
│   ├── HeapTest.java
│   ├── BSTTest.java
│   ├── GrafTest.java
│   ├── AVLVeSistemTest.java
│   └── TumTestleriCalistir.java
│
└── data/                         # CSV veri ve kalıcılık dosyaları
    ├── urunler.csv
    ├── depolar.csv
    ├── stok_hareketleri.csv
    ├── kullanicilar.csv
    ├── ilac_detaylari.csv
    ├── depo_detaylari.csv
    ├── hareket_detaylari.csv
    ├── geri_al_yigini.csv
    └── siparis_kuyrugu.csv
```

---

## 📐 UML Sınıf Diyagramı

```mermaid
classDiagram
    direction TB

    class Urun {
        -int id
        -String ad
        -String kategori
        -double fiyat
        -int adet
        -int kritikSeviye
        -int depoId
        +isKritikSeviyede() boolean
        +toCSV() String
        +fromCSV(String) Urun$
        +compareTo(Urun) int
    }

    class Depo {
        -int id
        -String ad
        -int kapasite
        -String konum
        +toCSV() String
        +fromCSV(String) Depo$
        +compareTo(Depo) int
    }

    class StokHareketi {
        -int urunId
        -String tur
        -int miktar
        -String tarih
        -int kaynakDepoId
        -int hedefDepoId
        +toCSV() String
        +fromCSV(String) StokHareketi$
    }

    class HashTable~K,V~ {
        -Entry[] tablo
        -int boyut
        +ekle(K, V) void
        +sil(K) V
        +bul(K) V
        +içeriyorMu(K) boolean
        +boyut() int
    }

    class LinkedList~T~ {
        -Node baş
        -int boyut
        +başaEkle(T) void
        +sonaEkle(T) void
        +sil(T) boolean
        +bul(T) T
    }

    class Stack~T~ {
        -Node tepe
        +push(T) void
        +pop() T
        +peek() T
        +isEmpty() boolean
    }

    class Queue~T~ {
        -Node ön
        -Node arka
        +enqueue(T) void
        +dequeue() T
        +peek() T
        +isEmpty() boolean
    }

    class MinHeap {
        -Urun[] dizi
        -int boyut
        +ekle(Urun) void
        +enKucukCikar() Urun
        +peek() Urun
        -yukariTasi(int) void
        -asagiTasi(int) void
    }

    class BST~T~ {
        -BSTNode kök
        +ekle(T) void
        +sil(T) void
        +ara(T) T
        +inOrder() List
    }

    class AVL~T~ {
        -AVLNode kök
        +ekle(T) void
        +sil(T) void
        +ara(T) T
        -solDondur(AVLNode) AVLNode
        -sagDondur(AVLNode) AVLNode
        -dengele(AVLNode) AVLNode
    }

    class Graf {
        -Map~Integer,List~ komşulukListesi
        +düğümEkle(int) void
        +kenarEkle(int, int, int) void
        +bfs(int) List
        +enKisaYol(int, int) List
    }

    class Siralama {
        +mergeSort(List) List$
        +quickSort(List) List$
    }

    class DepoYonetimi {
        -LinkedList~Urun~ urunListesi
        +depoEkle(Depo) void
        +depoSil(int) void
        +urunleriListele(int) void
        +transferYap(int, int, int) void
    }

    class DosyaYoneticisi {
        +urunleriYukle(String) List$
        +urunleriKaydet(List, String) void$
        +depolariYukle(String) List$
        +depolariKaydet(List, String) void$
    }

    class Menu {
        -Scanner scanner
        +anaMenuGoster() void
        +secimAl() int
    }

    class Main {
        +main(String[]) void$
    }

    %% İlişkiler
    Main --> Menu : kullanır
    Main --> HashTable : kullanır
    Main --> DepoYonetimi : kullanır
    DepoYonetimi --> LinkedList : depodaki ürünler
    DepoYonetimi --> Graf : depolar arası bağlantı
    HashTable --> Urun : saklar
    MinHeap --> Urun : öncelik sırası
    BST --> Urun : ada göre arama
    AVL --> Urun : fiyata göre arama
    Stack --> StokHareketi : geri alma
    Queue --> StokHareketi : sipariş kuyruğu
    DosyaYoneticisi --> Urun : okur/yazar
    DosyaYoneticisi --> Depo : okur/yazar
    Siralama --> Urun : sıralar
```

---

## 📋 İş Bölümü (Görev Dağılımı)

### 1️⃣ Muhammed Zeki Karadağ — Çekirdek Model, Veri Katmanı & Arayüz *(Ekip Koordinatörü)*

| Görev | Dosya(lar) | Durum |
|-------|-----------|-------|
| `Urun`, `Depo`, `StokHareketi`, `Kullanici` sınıfları | `model/*.java` | ✅ Tamamlandı |
| Ürünler için **Hash Table** (Separate Chaining + Rehash) | `veri/HashTable.java` | ✅ Tamamlandı |
| UTF-8 CSV kaydetme / yükleme katmanı | `veri/DosyaYoneticisi.java` | ✅ Tamamlandı |
| Konsol menüsü & EczaDepo Pro Web Sunucusu / Arayüzü | `main/*`, `web/*` | ✅ Tamamlandı |
| Git deposunu kurmak, ortak arayüzleri belirlemek | — | ✅ Tamamlandı |

### 2️⃣ Avaşin Adar Bayram — Depo Yönetimi, Test & Dokümantasyon

| Görev | Dosya(lar) | Durum |
|-------|-----------|-------|
| Depo ekleme / silme & **bağlı liste** ile ürün tutma | `depo/DepoYonetimi.java` | ✅ Tamamlandı |
| Depolar arası en kısa rota (**Graf & BFS**) | `depo/Graf.java` | ✅ Tamamlandı |
| Birim testleri | `test/*.java` | ✅ Tamamlandı |
| Dokümantasyon & sunum materyalleri | `docs/` | ✅ Tamamlandı |

### 3️⃣ Muzaffer Kalay — Stok İşlemleri (Stack, Queue, Heap)

| Görev | Dosya(lar) | Durum |
|-------|-----------|-------|
| **Stack** (LIFO) ile stok işlemi geri alma (undo) | `islem/Stack.java` | ✅ Tamamlandı |
| **Queue** (FIFO) ile sipariş kuyruğu işleme | `islem/Queue.java` | ✅ Tamamlandı |
| **Min-Heap** ile kritik stok önceliklendirme | `islem/Heap.java` | ✅ Tamamlandı |

### 4️⃣ Fırat Yağan — Arama, Sıralama & Raporlama

| Görev | Dosya(lar) | Durum |
|-------|-----------|-------|
| Ürünleri ada göre tutan **BST** | `arama/BST.java` | ✅ Tamamlandı |
| Ürünleri fiyata göre dengeleyen **AVL** ağacı | `arama/AVL.java` | ✅ Tamamlandı |
| Kararlı **Merge Sort** fiyat sıralaması | `arama/Siralama.java` | ✅ Tamamlandı |

---

## ▶️ Derleme, Çalıştırma ve Test

```powershell
# Tüm kaynak ve test dosyalarını derle
javac -encoding UTF-8 -d out model/*.java veri/*.java depo/*.java islem/*.java arama/*.java main/*.java web/*.java test/*.java

# 1) Tüm birim testlerini çalıştır
java -cp out test.TumTestleriCalistir

# 2) Web arayüzünü başlat (Tarayıcı: http://localhost:8080)
java -cp out web.Sunucu

# 3) Konsol menüsünü çalıştır
java -cp out main.Main
```

---

## 📂 Veri Dosyaları

### `data/urunler.csv`
```
id,ad,kategori,fiyat,adet,kritikSeviye,depoId,depoStoklari
1,XDsaprail,ilaç,754.9,21000,2000,2,2:21000
2,XDdesport,ilaç,980.0,35000,3000,1,1:35000
```

`adet` toplam stok miktarıdır. `depoStoklari` alanı `depoId:miktar` çiftlerini `|` ile ayırarak her depodaki miktarı saklar. Web arayüzü ve konsol aynı CSV dosyalarını kullanır; ek olarak `data/ilac_detaylari.csv`, `data/depo_detaylari.csv`, `data/hareket_detaylari.csv`, `data/kullanicilar.csv`, `data/geri_al_yigini.csv` ve `data/siparis_kuyrugu.csv` dosyalarıyla tam kalıcılık sağlanır.

### `data/depolar.csv`
```
id,ad,kapasite,konum
1,Merkez Depo,1000,Istanbul
2,Ege Deposu,500,Izmir
3,Anadolu Deposu,750,Ankara
```

---

## 📄 Lisans

Bu proje İnönü Üniversitesi Veri Yapıları dersi kapsamında geliştirilmektedir.
