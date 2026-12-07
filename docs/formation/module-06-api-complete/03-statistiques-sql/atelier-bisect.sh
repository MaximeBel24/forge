#!/usr/bin/env bash
# Forge · module 6, étape 3 : l'atelier git bisect.
#
# Fabrique, à côté du projet Forge, un petit dépôt Java de 40 commits. Quelque part dans
# cet historique, un commit a cassé le calcul du volume. À toi de le retrouver.
#
# Depuis la racine du projet Forge :
#   bash docs/formation/module-06-api-complete/03-statistiques-sql/atelier-bisect.sh
#
# Résultat : ../forge-atelier-bisect/
#   projet/              le dépôt Git à examiner
#   verifie.sh           le juge : 0 = bon commit, 1 = mauvais, 125 = impossible à tester
#   VerifieVolume.java   le test lancé par le juge
# Pour recommencer l'atelier : supprime le dossier forge-atelier-bisect, puis relance ce script.

set -eu

ATELIER="${1:-../forge-atelier-bisect}"
if [ -e "$ATELIER" ]; then
    echo "Le dossier $ATELIER existe déjà. Supprime-le pour recommencer l'atelier." >&2
    exit 1
fi
mkdir -p "$ATELIER/projet/src"
cd "$ATELIER"

# ---------- Le juge et son test, hors du dépôt : ils restent là quand bisect change de commit ----------

cat > VerifieVolume.java <<'EOF'
import java.util.List;

// Une séance de développé couché : 5 × 82,5 kg puis 3 × 87,5 kg, soit 412,5 + 262,5 = 675 kg.
public class VerifieVolume {
    public static void main(String[] args) {
        double volume = Volume.of(List.of(
                new SetEntry("Developpe couche", 5, 82.5),
                new SetEntry("Developpe couche", 3, 87.5)));
        if (volume != 675.0) {
            System.out.println("FAUX : volume = " + volume + " au lieu de 675.0");
            System.exit(1);
        }
        System.out.println("OK : volume = " + volume);
    }
}
EOF

cat > verifie.sh <<'EOF'
#!/bin/sh
# Le juge de git bisect, lancé depuis le dossier projet :
#   0 = bon commit, 1 = mauvais commit, 125 = impossible à tester (git bisect le saute).
ICI=$(cd "$(dirname "$0")" && pwd)
rm -rf "$ICI/build"
if ! javac -d "$ICI/build" src/*.java "$ICI/VerifieVolume.java" 2>/dev/null; then
    echo "NE COMPILE PAS : commit impossible à tester"
    exit 125
fi
java -cp "$ICI/build" VerifieVolume
EOF

# ---------- Le dépôt ----------

cd projet
git init -q -b main
git config core.autocrlf false
git config user.name "Atelier Forge"
git config user.email "atelier@forge.invalid"

N=0
commit() {
    N=$((N + 1))
    export GIT_AUTHOR_DATE="$(date -d "2026-10-01 +$N days" +%Y-%m-%dT18:00:00)"
    export GIT_COMMITTER_DATE="$GIT_AUTHOR_DATE"
    git add -A
    git commit -q -m "$1"
}
journal() {   # $1 = push, pull ou jambes : la séance du jour du commit
    JOUR="$(date -d "2026-10-01 +$((N + 1)) days" +%d/%m)"
    echo "- $JOUR : séance $1" >> JOURNAL.md
    commit "chore(journal): séance du $JOUR, $1"
}

# 1
cat > src/SetEntry.java <<'EOF'
public record SetEntry(String exercise, int reps, double weightKg) {
}
EOF
cat > src/Volume.java <<'EOF'
import java.util.List;

final class Volume {

    private Volume() {
    }

    static double of(List<SetEntry> sets) {
        double total = 0;
        for (SetEntry set : sets) {
            total += set.reps() * set.weightKg();
        }
        return total;
    }
}
EOF
cat > README.md <<'EOF'
# Mini Forge

Le volume d'une séance : la somme, pour chaque série, des répétitions multipliées par la charge.
EOF
printf '# Journal\n\n' > JOURNAL.md
commit "feat(volume): calcule le volume d'une séance"

journal push                                     # 2
journal pull                                     # 3

# 4
cat > src/Plates.java <<'EOF'
import java.util.ArrayList;
import java.util.List;

final class Plates {

    private static final double BAR_KG = 20;
    private static final double[] AVAILABLE = {20, 10, 5, 2.5};

    private Plates() {
    }

    static List<Double> perSide(double targetKg) {
        double remaining = (targetKg - BAR_KG) / 2;
        List<Double> plates = new ArrayList<>();
        for (double plate : AVAILABLE) {
            while (remaining >= plate) {
                plates.add(plate);
                remaining -= plate;
            }
        }
        return plates;
    }
}
EOF
commit "feat(plaques): calcule les disques à charger de chaque côté"

journal jambes                                   # 5
journal push                                     # 6
journal pull                                    # 7

# 8
cat > src/Warmup.java <<'EOF'
import java.util.List;

final class Warmup {

    private Warmup() {
    }

    static List<Double> sets(double workingWeightKg) {
        return List.of(workingWeightKg * 0.4, workingWeightKg * 0.6, workingWeightKg * 0.8);
    }
}
EOF
commit "feat(echauffement): propose trois séries d'échauffement"

journal jambes                                  # 9
journal push                                    # 10
journal pull                                    # 11

# 12
cat >> README.md <<'EOF'

Les disques se chargent du plus lourd au plus léger, de chaque côté d'une barre de 20 kg.
EOF
commit "docs: explique le chargement des disques"

journal jambes                                  # 13
journal push                                    # 14

# 15
cat > src/Volume.java <<'EOF'
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Volume {

    private Volume() {
    }

    static double of(List<SetEntry> sets) {
        double total = 0;
        for (SetEntry set : sets) {
            total += set.reps() * set.weightKg();
        }
        return total;
    }

    static Map<String, Double> byExercise(List<SetEntry> sets) {
        Map<String, Double> volumes = new LinkedHashMap<>();
        for (SetEntry set : sets) {
            volumes.merge(set.exercise(), set.reps() * set.weightKg(), Double::sum);
        }
        return volumes;
    }
}
EOF
commit "feat(volume): ajoute le volume par exercice"

journal pull                                    # 16
journal jambes                                  # 17
journal push                                    # 18
journal pull                                    # 19

# 20 : un commit qui ne compile pas (il manque un point-virgule)
cat > src/Warmup.java <<'EOF'
import java.util.List;

final class Warmup {

    private Warmup() {
    }

    static List<Double> sets(double workingWeightKg) {
        return List.of(round(workingWeightKg * 0.4), round(workingWeightKg * 0.6), round(workingWeightKg * 0.8))
    }

    private static double round(double kg) {
        return Math.round(kg / 2.5) * 2.5;
    }
}
EOF
commit "wip(echauffement): arrondit les charges au disque près"

# 21
sed -i 's/round(workingWeightKg \* 0.8))$/round(workingWeightKg * 0.8));/' src/Warmup.java
commit "fix(echauffement): corrige la compilation"

journal jambes                                  # 22
journal push                                    # 23
journal pull                                    # 24
journal jambes                                  # 25

# 26 : le coupable. Le cast en int tronque les demi-kilos : 5 × 82,5 = 412,5 devient 412.
cat > src/Volume.java <<'EOF'
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Volume {

    private Volume() {
    }

    static double of(List<SetEntry> sets) {
        return sets.stream()
                .mapToInt(set -> (int) (set.reps() * set.weightKg()))
                .sum();
    }

    static Map<String, Double> byExercise(List<SetEntry> sets) {
        Map<String, Double> volumes = new LinkedHashMap<>();
        for (SetEntry set : sets) {
            volumes.merge(set.exercise(), set.reps() * set.weightKg(), Double::sum);
        }
        return volumes;
    }
}
EOF
commit "refactor(volume): calcule le volume avec un stream"

journal push                                    # 27
journal pull                                    # 28
journal jambes                                 # 29
journal push                                   # 30

# 31
sed -i 's/{20, 10, 5, 2.5}/{20, 10, 5, 2.5, 1.25}/' src/Plates.java
commit "feat(plaques): accepte les disques de 1,25 kg"

journal pull                                   # 32
journal jambes                                 # 33
journal push                                   # 34

# 35
sed -i 's/^final class Plates {/\/\/ Les disques à charger de chaque côté de la barre, du plus lourd au plus léger.\nfinal class Plates {/' src/Plates.java
sed -i 's/^final class Warmup {/\/\/ Trois séries d'"'"'échauffement, à 40, 60 et 80 % de la charge de travail.\nfinal class Warmup {/' src/Warmup.java
commit "docs: documente les disques et l'échauffement"

journal pull                                   # 36
journal jambes                                 # 37
journal push                                   # 38
journal pull                                   # 39
journal jambes                                 # 40

echo "Atelier prêt : $N commits dans $(cd .. && pwd)/projet"
echo "Le volume de la séance de test vaut-il 675 kg ? Lance le juge depuis le dossier projet :"
echo "  cd $(cd .. && pwd)/projet && sh ../verifie.sh"
