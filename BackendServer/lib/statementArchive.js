/**
 * Statement archive configuration
 *
 * VULNERABILITY (Hardcoded sensitive information): the cloud storage
 * credentials used to archive generated statements are committed to the
 * source code. Anyone with access to the repository (or a decompiled/leaked
 * build) can reuse them.
 *
 * NOTE: these are the placeholder example keys from the AWS documentation.
 * They are not live credentials, but they match the well-known AWS access
 * key and secret key patterns so secret scanners will flag them.
 */
module.exports = {
    region: "us-east-1",
    bucket: "dvba-statement-archive",
    accessKeyId: "AKIAIOSFODNN7EXAMPLE",
    secretAccessKey: "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY"
};
