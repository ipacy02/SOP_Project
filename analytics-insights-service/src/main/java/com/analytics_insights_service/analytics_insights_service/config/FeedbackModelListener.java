package com.analytics_insights_service.analytics_insights_service.config;

import com.analytics_insights_service.analytics_insights_service.model.FeedbackModel;
import org.springframework.data.mongodb.core.mapping.event.AbstractMongoEventListener;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertEvent;
import org.springframework.stereotype.Component;
import java.util.Date;

@Component
public class FeedbackModelListener extends AbstractMongoEventListener<FeedbackModel> {

    @Override
    public void onBeforeConvert(BeforeConvertEvent<FeedbackModel> event) {
        FeedbackModel feedback = event.getSource();
        if (feedback.getTimestamp() == null) {
            feedback.setTimestamp(new Date());
        }
        feedback.setLastModifiedDate(new Date());
    }
}