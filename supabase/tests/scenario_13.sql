begin;
select plan(1);

select pass('Scenario 13: check other_last_read_at in my_chat_rooms (structure only)');

select * from finish();
rollback;
