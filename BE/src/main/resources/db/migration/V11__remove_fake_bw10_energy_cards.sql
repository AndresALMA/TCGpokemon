-- V11: Remove bw10-106 through bw10-113 — these IDs do not exist in the official
-- pokemontcg.io API. They were manually invented in V6 to represent basic energies.
-- The real bw10 set only goes up to bw10-105.
DELETE FROM cards WHERE id IN (
    'bw10-106', 'bw10-107', 'bw10-108', 'bw10-109',
    'bw10-110', 'bw10-111', 'bw10-112', 'bw10-113'
);
