package dk.ek.stylezone.models;

import java.util.List;

public record Product(int id, String name, int price, String category, String description, String usage) {
    public static final List<Product> CATALOG = List.of(
            new Product(0, "Matte Clay", 169, "Styling", "Mat finish og stærkt hold til korte frisurer.",
                    "Fordel en lille mængde mellem håndfladerne, og arbejd den ind i tørt hår. Form frisuren med fingrene."),
            new Product(1, "Sea Salt Spray", 149, "Styling", "Giver håret struktur og let volumen.",
                    "Spray i fugtigt hår. Kram håret let, og lad det lufttørre for mere struktur."),
            new Product(2, "Beard Oil", 189, "Skægpleje", "Blødgørende olie til skæg og hud.",
                    "Varm et par dråber mellem hænderne, og massér olien ind i skægget fra rod til spids."),
            new Product(3, "Styling Cream", 159, "Styling", "Let stylingcreme med fleksibelt hold.",
                    "Fordel en lille mængde i håndklædetørt hår, og form frisuren med hænderne."),
            new Product(4, "Shampoo", 179, "Hårpleje", "Mild rens til hår og hovedbund.",
                    "Massér shampooen ind i vådt hår og hovedbund. Skyl grundigt."),
            new Product(5, "Pomade", 169, "Styling", "Klassisk styling med glans og formbart hold.",
                    "Gnid en lille mængde mellem hænderne, og fordel den i let fugtigt hår. Brug en kam til at forme frisuren."),
            new Product(6, "Hair Spray", 149, "Styling", "Fikserer frisuren med en fin spray.",
                    "Spray let og jævnt på den færdige frisure. Følg anvisningerne på emballagen."),
            new Product(7, "Conditioner", 179, "Hårpleje", "Plejende balsam, der gør håret lettere at rede ud.",
                    "Fordel balsammen i længder og spidser efter shampoo. Skyl grundigt.")
    );

    public static Product find(int id) {
        return CATALOG.stream().filter(p -> p.id == id).findFirst().orElseThrow(IllegalArgumentException::new);
    }
}
