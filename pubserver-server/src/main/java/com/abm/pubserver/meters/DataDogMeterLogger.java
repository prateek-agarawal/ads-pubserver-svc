package com.abm.pubserver.meters;

import com.king.metrics.logging.MeterLogger;
import com.king.metrics.metering.MeterDeclaration;
import com.king.metrics.util.MeterTaskScheduler;
import com.king.metrics.util.TimeSlice;
import com.timgroup.statsd.StatsDClient;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.slf4j.Logger;

import java.time.LocalDateTime;
import java.util.Arrays;

import static org.slf4j.LoggerFactory.getLogger;

/**
 * This class translates King Meters to DataDog Metrics.
 */
public class DataDogMeterLogger implements MeterLogger {
    private final Logger logger = getLogger(getClass());

    private final MeterDeclaration.TagValue[] defaultTagValues;
    private final StatsDClient statsDClient;

    public DataDogMeterLogger(StatsDClient statsDClient, MeterTaskScheduler meterTaskScheduler, MeterDeclaration.TagValue... defaultTagValues) {
        this.defaultTagValues = defaultTagValues;

        this.statsDClient = statsDClient;
    }


    /**
     * Counter is exactly that. Use it to count things. Like database queries or requests from clients or errors.
     * You can get accumulated count but in my experience you typically end up rendering counters as rates when grafing.
     *
     * @param meter
     * @param timeSlice
     * @param sum
     * @param delta
     */
    @Override
    public void logCounter(MeterDeclaration meter, TimeSlice timeSlice, long sum, long delta) {
        logger.trace("Logging metric={}, sum={}, delta={}, time={}, timescale={}, end time={}",
                meter.getName(), sum, delta, LocalDateTime.now(), timeSlice.timeScale.shortName, timeSlice.endTimeMillis);
        (new CounterStats(meter, timeSlice, sum, delta)).sendToDataDog();
    }

    /**
     * Value meters are good for tracking a value that fluctuates in size. An example could be a work-queue or a
     * connection pool size. To use it you should update the value any time it changes. For example, every time a job is
     * added to the queue you increment the value and when take a job from the queue you decrement it.
     * <p>
     * The value will track min, max and integral of the value over a time window. Min and Max are what they sound like,
     * integral is actually a mathematical integral over time of the value. It amounts to a weighted normalized mean of
     * the value. So for instance a queue that is typically empty, spiked to length 50 for a few milliseconds and then
     * went back to zero will have min=0, max=50 and integral=~0. If the queue typically hovers between 20-30 and
     * sometimes spikes above that then you should get min=20, max=150 and integral ~25
     *
     * @param meter
     * @param timeSlice
     * @param integralValue
     * @param minValue
     * @param maxValue
     */
    @Override
    public void logValue(MeterDeclaration meter, TimeSlice timeSlice, long integralValue, long minValue, long maxValue) {
        logger.trace("Logging metric={}, integralValue={}, min={}, max={}, time={}, timescale={}, end time={}",
                meter.getName(), integralValue, minValue, maxValue, LocalDateTime.now(), timeSlice.timeScale.shortName, timeSlice.endTimeMillis);

        (new ValueStats(meter, timeSlice, integralValue, minValue, maxValue)).sendToDataDog();
    }

    /**
     * Sampler is good for any case where you are collecting measurements of lots of things. Obvious example would be
     * database round-trip latency. You time the database call and then log a sample.
     * <p>
     * The sampler will keep track of count, total, min, max and mean for your set time window. It is a cheaper version
     * of histogram.
     * <p>
     * You can also derive query rate out of the sampler since it implicitly keeps a count.
     *
     * @param meter
     * @param timeSlice
     * @param count
     * @param sum
     * @param minValue
     * @param maxValue
     */
    @Override
    public void logSample(MeterDeclaration meter, TimeSlice timeSlice, long count, long sum, long minValue, long maxValue) {
        logger.trace("Logging metric={}, count={}, sum={}, min={}, max={}, time={}, timescale={}, end time={}",
                meter.getName(), count, sum, minValue, maxValue, LocalDateTime.now(), timeSlice.timeScale.shortName, timeSlice.endTimeMillis);

        (new SampleStats(meter, timeSlice, count, sum, minValue, maxValue)).sendToDataDog();
    }


    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    private abstract class MeterStats {
        protected MeterDeclaration meter;
        protected TimeSlice timeSlice;

        public abstract void sendToDataDog();

        protected String[] getTags() {
            MeterDeclaration.TagValue[] tagValues = meter.getTagValues();
            String[] tags = new String[tagValues.length + defaultTagValues.length];
            int ind = 0;
            for (MeterDeclaration.TagValue tg : defaultTagValues) {
                tags[ind++] = tg.getTag() + ":" + tg.getValue();
            }
            for (MeterDeclaration.TagValue tg : tagValues) {
                tags[ind++] = tg.getTag() + ":" + tg.getValue();
            }
            logger.trace("Tag values for metric {}: {}", meter.getName(), Arrays.deepToString(tags));
            return tags;
        }
    }

    @Data
    private class CounterStats extends MeterStats {
        private long sum;
        private long delta;

        public CounterStats(MeterDeclaration meter, TimeSlice timeSlice, long sum, long delta) {
            super(meter, timeSlice);
            this.sum = sum;
            this.delta = delta;
        }

        @Override
        public void sendToDataDog() {
            String name = meter.getName();
            logger.trace("Sending {} as Counter", name);
            statsDClient.count(name, delta, getTags());
        }
    }

    @Data
    @AllArgsConstructor
    private class ValueStats extends MeterStats {
        private long integralValue;
        private long minValue;
        private long maxValue;

        public ValueStats(MeterDeclaration meter, TimeSlice timeSlice, long integralValue, long minValue, long maxValue) {
            super(meter, timeSlice);
            this.integralValue = integralValue;
            this.minValue = minValue;
            this.maxValue = maxValue;
        }

        @Override
        public void sendToDataDog() {
            String name = meter.getName();
            logger.trace("Sending {} as Gauge", name);
            statsDClient.gauge(name + ".integralValue", integralValue, getTags());
            statsDClient.gauge(name + ".minValue", minValue, getTags());
            statsDClient.gauge(name + ".maxValue", maxValue, getTags());
        }
    }

    @Data
    @AllArgsConstructor
    private class SampleStats extends MeterStats {
        private long count;
        private long sum;
        private long minValue;
        private long maxValue;

        public SampleStats(MeterDeclaration meter, TimeSlice timeSlice, long count, long sum, long minValue, long maxValue) {
            super(meter, timeSlice);
            this.count = count;
            this.sum = sum;
            this.minValue = minValue;
            this.maxValue = maxValue;
        }

        @Override
        public void sendToDataDog() {
            String name = meter.getName();
            logger.trace("Sending {} as Histogram", name);
            statsDClient.histogram(name, (count > 0 ? (sum / count) : sum), getTags());

        }
    }
}

