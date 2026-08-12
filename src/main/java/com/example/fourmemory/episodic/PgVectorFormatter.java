package com.example.fourmemory.episodic;

import org.springframework.stereotype.Component;

@Component
public class PgVectorFormatter {

    public String format(float[] vector) {
        StringBuilder builder =
                new StringBuilder("[");

        for (int index = 0; index < vector.length; index++) {
            if (index > 0) {
                builder.append(',');
            }

            builder.append(vector[index]);
        }

        return builder.append(']').toString();
    }
}