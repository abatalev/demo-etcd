package com.abatalev.demo.etcd.helper;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.observation.ObservationView;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// @Component
public class TestObservationHandler implements ObservationHandler<Observation.Context> {

    private static final Logger log = LoggerFactory.getLogger(TestObservationHandler.class);

    private List<Observation.Context> spans = new ArrayList<>();

    public List<Observation.Context> getSpans() {
        return spans;
    }

    @Override
    public void onStart(Observation.Context context) {
        spans.add(context);
        // log.info("onStart {} {}", context.getName(), context.getParentObservation());
    }

    @Override
    public void onStop(Observation.Context context) {
        // log.info("onStop {}", context.getName());
    }

    @Override
    public boolean supportsContext(Observation.Context context) {
        return true;
    }

    public int getSpanCount() {
        return spans.size();
    }

    public void showSpans() {
        log.info("-----------------------------------");
        spans.forEach((k) -> {
            String vvn = "";
            ObservationView vv = k.getParentObservation();
            if (vv != null) {
                vvn = vv.getContextView().getName();
            }
            log.info("span {} {}", k.getName(), vvn);
        });
        log.info("-----------------------------------");
    }
}
