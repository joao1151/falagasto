package br.com.falagasto.domain;

/** Something the person should look at before confirming a draft. */
public enum DraftIssue {
    /** No usable amount: the draft cannot be saved until one is typed. */
    AMOUNT_MISSING,
    /** The amount suggested by the model was never said in the transcript. */
    AMOUNT_NOT_IN_TRANSCRIPT,
    /** Large enough that a transcription slip ("mil" for "mil e...") would hurt. */
    AMOUNT_UNUSUALLY_HIGH,
    /** The suggested date was in the future or unreadable, so today was used. */
    DATE_REPLACED_BY_TODAY,
    /** No known category matched. */
    CATEGORY_UNKNOWN
}
