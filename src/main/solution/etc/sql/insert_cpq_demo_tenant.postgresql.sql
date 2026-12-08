-- Quote services need a tenant on a clean demo instance.
INSERT INTO dde_tenant (tenantid, tenantname, enabled, isparent__)
VALUES ('CPQ_DEMO', 'CPQ Demo', '1', '0')
ON CONFLICT (tenantid) DO NOTHING;
