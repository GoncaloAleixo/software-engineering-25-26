<template>
  <v-card class="table">
    <div class="text-h3">{{ activity.name }}</div>
    <v-data-table
      :headers="headers"
      :items="shifts"
      :search="search"
      disable-pagination
      :hide-default-footer="true"
      :mobile-breakpoint="0"
      data-cy="activityShiftsTable"
    >
      <template v-slot:top>
        <v-card-title>
          <v-text-field
            v-model="search"
            append-icon="search"
            label="Search"
            class="mx-2"
          />
          <v-spacer />
          <v-btn
            color="primary"
            dark
            @click="newShift"
            v-if="activity.state === 'APPROVED'"
            data-cy="newShift"
            >New Shift</v-btn
          >
          <v-spacer />
          <v-btn
            color="primary"
            dark
            @click="getActivities"
            data-cy="getActivities"
            >Activities</v-btn
          >
        </v-card-title>
      </template>
    </v-data-table>
    <shift-dialog
      v-if="currentShift && editShiftDialog"
      v-model="editShiftDialog"
      :shift="currentShift"
      v-on:save-shift="onSaveShift"
      v-on:close-shift-dialog="onCloseShiftDialog"
    />
  </v-card>
</template>

<script lang="ts">
import { Component, Vue } from 'vue-property-decorator';
import RemoteServices from '@/services/RemoteServices';
import Activity from '@/models/activity/Activity';
import Shift from '@/models/shift/Shift';
import ShiftDialog from '@/views/member/ShiftDialog.vue';

@Component({
  components: {
    'shift-dialog': ShiftDialog,
  },
})
export default class InstitutionActivityShiftsView extends Vue {
  activity: Activity = new Activity();
  shifts: Shift[] = [];
  search: string = '';
  currentShift: Shift | null = null;
  editShiftDialog: boolean = false;

  headers: object = [
    {
      text: 'Location',
      value: 'location',
      align: 'left',
      width: '40%',
    },
    {
      text: 'Participants Limit',
      value: 'participantsLimit',
      align: 'left',
      width: '20%',
    },
    {
      text: 'Start Time',
      value: 'formattedStartTime',
      align: 'left',
      width: '20%',
    },
    {
      text: 'End Time',
      value: 'formattedEndTime',
      align: 'left',
      width: '20%',
    },
  ];

  async created() {
    const activity = this.$store.getters.getActivity;
    if (activity !== null && activity.id !== null) {
      this.activity = activity;
      const activityId = activity.id;
      await this.$store.dispatch('loading');
      try {
        this.shifts = await RemoteServices.getShiftsByActivity(activityId);
      } catch (error) {
        await this.$store.dispatch('error', error);
      }
      await this.$store.dispatch('clearLoading');
    } else {
      await this.$router
        .push({ name: 'institution-activities' })
        .catch(() => {});
    }
  }

  newShift() {
    this.currentShift = new Shift();
    this.currentShift.activityId = this.activity.id;
    this.editShiftDialog = true;
  }

  onCloseShiftDialog() {
    this.currentShift = null;
    this.editShiftDialog = false;
  }

  onSaveShift(shift: Shift) {
    this.shifts = this.shifts.filter((s) => s.id !== shift.id);
    this.shifts.unshift(shift);
    this.currentShift = null;
    this.editShiftDialog = false;
  }

  async getActivities() {
    await this.$store.dispatch('setActivity', null);
    await this.$router.push({ name: 'institution-activities' }).catch(() => {});
  }
}
</script>
