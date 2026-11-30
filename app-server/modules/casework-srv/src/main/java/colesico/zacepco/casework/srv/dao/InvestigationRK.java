/*
 * Copyright (c) 2026 Vladlen V. Larionov.
 * Licensed under the Apache License, Version 2.0 (the "License").
 * You may obtain a copy of the License at http://apache.org
 */

package colesico.zacepco.casework.srv.dao;

import colesico.framework.jdbirec.RecordKit;
import colesico.framework.jdbirec.RecordKitApi;
import colesico.zacepco.casework.srv.model.Investigation;

@RecordKit
public interface InvestigationRK extends RecordKitApi<Investigation> {
    String VIEW_STATE = "state";
    String TAG_SATE = "#state";
}
