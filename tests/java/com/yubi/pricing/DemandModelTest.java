package com.yubi.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class DemandModelTest {

    private static List<double[]> data(double elasticity, double noise) {
        Random random = new Random(11);
        List<double[]> rows = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            double price = 90 + 20 * random.nextDouble();
            rows.add(new double[] {price,
                    1000 * Math.pow(price / 100, elasticity) * Math.exp(noise * random.nextGaussian())});
        }
        return rows;
    }

    @Test
    void recoversExactElasticityFromCleanData() {
        DemandModel model = DemandModel.fit(data(-2.0, 0));
        assertEquals(-2.0, model.elasticity(), 1e-9);
        assertEquals(1000, model.quantityAt(100), 1e-6);
    }

    @Test
    void recoversElasticityFromNoisyData() {
        DemandModel model = DemandModel.fit(data(-1.3, 0.02));
        assertEquals(-1.3, model.elasticity(), 3 * model.standardError());
    }

    @Test
    void rejectsDataThatCannotGiveAnAnswer() {
        double[] same = {100, 5};
        assertThrows(IllegalArgumentException.class, () -> DemandModel.fit(List.of(same, same, same)));
        assertThrows(IllegalArgumentException.class, () -> DemandModel.fit(List.of(same, same)));
        assertThrows(IllegalArgumentException.class,
                () -> DemandModel.fit(List.of(same, new double[] {101, 0}, new double[] {102, 4})));
    }

    @Test
    void csvReportsTheBadLine() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> Csv.twoColumns(new StringReader("price,quantity\n100,abc\n")));
        assertEquals("line 2: not a number", e.getMessage());
    }
}
