/*
 * Copyright (c) Contributors to the Eclipse Foundation
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information regarding copyright ownership.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package de.tudarmstadt.ukp.inception.assistant.index;

import java.io.IOException;

import org.apache.lucene.codecs.KnnVectorsFormat;
import org.apache.lucene.codecs.KnnVectorsReader;
import org.apache.lucene.codecs.KnnVectorsWriter;
import org.apache.lucene.codecs.lucene104.Lucene104Codec;
import org.apache.lucene.codecs.lucene99.Lucene99HnswVectorsFormat;
import org.apache.lucene.index.SegmentReadState;
import org.apache.lucene.index.SegmentWriteState;

public class HighDimensionLucene104Codec
    extends Lucene104Codec
{
    private final KnnVectorsFormat defaultKnnVectorsFormat;

    public HighDimensionLucene104Codec(int aDimension)
    {
        var knnFormat = new Lucene99HnswVectorsFormat();
        defaultKnnVectorsFormat = new HighDimensionKnnVectorsFormat(knnFormat, aDimension);
    }

    @Override
    public KnnVectorsFormat getKnnVectorsFormatForField(String field)
    {
        return defaultKnnVectorsFormat;
    }

    private static class HighDimensionKnnVectorsFormat
        extends KnnVectorsFormat
    {
        private final KnnVectorsFormat knnFormat;
        private final int maxDimensions;

        public HighDimensionKnnVectorsFormat(KnnVectorsFormat aKnnFormat, int aMaxDimensions)
        {
            super(aKnnFormat.getName());
            knnFormat = aKnnFormat;
            maxDimensions = aMaxDimensions;
        }

        @Override
        public KnnVectorsWriter fieldsWriter(SegmentWriteState aState) throws IOException
        {
            return knnFormat.fieldsWriter(aState);
        }

        @Override
        public KnnVectorsReader fieldsReader(SegmentReadState aState) throws IOException
        {
            return knnFormat.fieldsReader(aState);
        }

        @Override
        public int getMaxDimensions(String fieldName)
        {
            return maxDimensions;
        }
    }
}
