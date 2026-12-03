<template>
  <div class="right-board">
    <el-tabs v-model="currentTab" class="center-tabs">
      <el-tab-pane :label="$t('Component properties')" name="field" />
      <el-tab-pane :label="$t('Form properties')" name="form" />
    </el-tabs>
    <div class="field-box">
      <a class="document-link" target="_blank" :href="documentLink" :title="$t('View component documentation')">
        <i class="el-icon-link" />
      </a>
      <el-scrollbar class="right-scrollbar">
        <!-- Component properties -->
        <el-form v-show="currentTab==='field' && showField" size="small" label-width="90px">
          <el-form-item v-if="activeData.changeTag" :label="$t('Component type')">
            <el-select
              v-model="activeData.tagIcon"
              :placeholder="$t('Please select component type')"
              :style="{width: '100%'}"
              @change="tagChange"
            >
              <el-option-group v-for="group in tagList" :key="group.label" :label="group.label">
                <el-option
                  v-for="item in group.options"
                  :key="item.label"
                  :label="item.label"
                  :value="item.tagIcon"
                >
                  <svg-icon class="node-icon" :icon-class="item.tagIcon" />
                  <span> {{ item.label }}</span>
                </el-option>
              </el-option-group>
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeData.vModel!==undefined" :label="$t('Field name')">
            <el-input v-model="activeData.vModel" :placeholder="$t('Please enter a field name（v-model）')" />
          </el-form-item>
          <el-form-item v-if="activeData.componentName!==undefined" :label="$t('component name')">
            {{ activeData.componentName }}
          </el-form-item>
          <el-form-item v-if="activeData.label!==undefined" :label="$t('Title')">
            <el-input v-model="activeData.label" :placeholder="$t('Please enter a title')" />
          </el-form-item>
          <el-form-item v-if="activeData.placeholder!==undefined" :label="$t('placeholder reminder')">
            <el-input v-model="activeData.placeholder" :placeholder="$t('Please enter a placeholder tip')" />
          </el-form-item>
          <el-form-item v-if="activeData['start-placeholder']!==undefined" :label="$t('Start occupying space')">
            <el-input v-model="activeData['start-placeholder']" :placeholder="$t('Please enter a placeholder tip')" />
          </el-form-item>
          <el-form-item v-if="activeData['end-placeholder']!==undefined" :label="$t('End space occupation')">
            <el-input v-model="activeData['end-placeholder']" :placeholder="$t('Please enter a placeholder tip')" />
          </el-form-item>
          <el-form-item v-if="activeData.span!==undefined" :label="$t('Form Grid')">
            <el-slider v-model="activeData.span" :max="24" :min="1" :marks="{12:''}" @change="spanChange" />
          </el-form-item>
          <el-form-item v-if="activeData.layout==='rowFormItem'" :label="$t('Grid interval')">
            <el-input-number v-model="activeData.gutter" :min="0" :placeholder="$t('Grid interval')" />
          </el-form-item>
          <el-form-item v-if="activeData.layout==='rowFormItem'" :label="$t('Layout mode')">
            <el-radio-group v-model="activeData.type">
              <el-radio-button label="default" />
              <el-radio-button label="flex" />
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.justify!==undefined&&activeData.type==='flex'" :label="$t('Arrange horizontally')">
            <el-select v-model="activeData.justify" :placeholder="$t('Please select horizontal arrangement')" :style="{width: '100%'}">
              <el-option
                v-for="(item, index) in justifyOptions"
                :key="index"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeData.align!==undefined&&activeData.type==='flex'" :label="$t('vertical arrangement')">
            <el-radio-group v-model="activeData.align">
              <el-radio-button label="top" />
              <el-radio-button label="middle" />
              <el-radio-button label="bottom" />
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.labelWidth!==undefined" :label="$t('Label width')">
            <el-input v-model.number="activeData.labelWidth" type="number" :placeholder="$t('Please enter the label width')" />
          </el-form-item>
          <el-form-item v-if="activeData.style&&activeData.style.width!==undefined" :label="$t('Component width')">
            <el-input v-model="activeData.style.width" :placeholder="$t('Please enter the component width')" clearable />
          </el-form-item>
          <el-form-item v-if="activeData.vModel!==undefined" :label="$t('Default value')">
            <el-input
              :value="setDefaultValue(activeData.defaultValue)"
              :placeholder="$t('Please enter the default value')"
              @input="onDefaultValueInput"
            />
          </el-form-item>
          <el-form-item v-if="activeData.tag==='el-checkbox-group'" :label="$t('should select at least')">
            <el-input-number
              :value="activeData.min"
              :min="0"
              :placeholder="$t('should select at least')"
              @input="$set(activeData, 'min', $event?$event:undefined)"
            />
          </el-form-item>
          <el-form-item v-if="activeData.tag==='el-checkbox-group'" :label="$t('Optional at most')">
            <el-input-number
              :value="activeData.max"
              :min="0"
              :placeholder="$t('Optional at most')"
              @input="$set(activeData, 'max', $event?$event:undefined)"
            />
          </el-form-item>
          <el-form-item v-if="activeData.prepend!==undefined" :label="$t('prefix')">
            <el-input v-model="activeData.prepend" :placeholder="$t('Please enter the prefix')" />
          </el-form-item>
          <el-form-item v-if="activeData.append!==undefined" :label="$t('Suffix')">
            <el-input v-model="activeData.append" :placeholder="$t('Please enter the suffix')" />
          </el-form-item>
          <el-form-item v-if="activeData['prefix-icon']!==undefined" :label="$t('front icon')">
            <el-input v-model="activeData['prefix-icon']" :placeholder="$t('Please enter the previous icon name')">
              <el-button slot="append" icon="el-icon-thumb" @click="openIconsDialog('prefix-icon')">
                {{ $t('Select') }}
              </el-button>
            </el-input>
          </el-form-item>
          <el-form-item v-if="activeData['suffix-icon'] !== undefined" :label="$t('back icon')">
            <el-input v-model="activeData['suffix-icon']" :placeholder="$t('Please enter the icon name')">
              <el-button slot="append" icon="el-icon-thumb" @click="openIconsDialog('suffix-icon')">
                {{ $t('Select') }}
              </el-button>
            </el-input>
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-cascader'" :label="$t('option separator')">
            <el-input v-model="activeData.separator" :placeholder="$t('Please enter option separator')" />
          </el-form-item>
          <el-form-item v-if="activeData.autosize !== undefined" :label="$t('Minimum number of lines')">
            <el-input-number v-model="activeData.autosize.minRows" :min="1" :placeholder="$t('Minimum number of lines')" />
          </el-form-item>
          <el-form-item v-if="activeData.autosize !== undefined" :label="$t('Maximum number of rows')">
            <el-input-number v-model="activeData.autosize.maxRows" :min="1" :placeholder="$t('Maximum number of rows')" />
          </el-form-item>
          <el-form-item v-if="activeData.min !== undefined" :label="$t('minimum value')">
            <el-input-number v-model="activeData.min" :placeholder="$t('minimum value')" />
          </el-form-item>
          <el-form-item v-if="activeData.max !== undefined" :label="$t('Maximum value')">
            <el-input-number v-model="activeData.max" :placeholder="$t('Maximum value')" />
          </el-form-item>
          <el-form-item v-if="activeData.step !== undefined" :label="$t('step size')">
            <el-input-number v-model="activeData.step" :placeholder="$t('Number of steps')" />
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-input-number'" :label="$t('Accuracy')">
            <el-input-number v-model="activeData.precision" :min="0" :placeholder="$t('Accuracy')" />
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-input-number'" :label="$t('Button position')">
            <el-radio-group v-model="activeData['controls-position']">
              <el-radio-button label="">
                {{ $t('Default') }}
              </el-radio-button>
              <el-radio-button label="right">
                {{ $t('Right') }}
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData.maxlength !== undefined" :label="$t('Maximum input')">
            <el-input v-model="activeData.maxlength" :placeholder="$t('Please enter the character length')">
              <template slot="append">
                 {{ $t('characters') }}
              </template>
            </el-input>
          </el-form-item>
          <el-form-item v-if="activeData['active-text'] !== undefined" :label="$t('Turn on prompts')">
            <el-input v-model="activeData['active-text']" :placeholder="$t('Please enter the opening prompt')" />
          </el-form-item>
          <el-form-item v-if="activeData['inactive-text'] !== undefined" :label="$t('Close prompt')">
            <el-input v-model="activeData['inactive-text']" :placeholder="$t('Please enter a shutdown prompt')" />
          </el-form-item>
          <el-form-item v-if="activeData['active-value'] !== undefined" :label="$t('Open value')">
            <el-input
              :value="setDefaultValue(activeData['active-value'])"
              :placeholder="$t('Please enter the enable value')"
              @input="onSwitchValueInput($event, 'active-value')"
            />
          </el-form-item>
          <el-form-item v-if="activeData['inactive-value'] !== undefined" :label="$t('Close value')">
            <el-input
              :value="setDefaultValue(activeData['inactive-value'])"
              :placeholder="$t('Please enter a shutdown value')"
              @input="onSwitchValueInput($event, 'inactive-value')"
            />
          </el-form-item>
          <el-form-item
            v-if="activeData.type !== undefined && 'el-date-picker' === activeData.tag"
            :label="$t('Time type')"
          >
            <el-select
              v-model="activeData.type"
              :placeholder="$t('Please select a time type')"
              :style="{ width: '100%' }"
              @change="dateTypeChange"
            >
              <el-option
                v-for="(item, index) in dateOptions"
                :key="index"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeData.name !== undefined" :label="$t('File field name')">
            <el-input v-model="activeData.name" :placeholder="$t('Please enter the upload file field name')" />
          </el-form-item>
          <el-form-item v-if="activeData.accept !== undefined" :label="$t('File Type')">
            <el-select
              v-model="activeData.accept"
              :placeholder="$t('Please select file type')"
              :style="{ width: '100%' }"
              clearable
            >
              <el-option :label="$t('Pictures')" value="image/*" />
              <el-option :label="$t('Video')" value="video/*" />
              <el-option :label="$t('Audio')" value="audio/*" />
              <el-option label="excel" value=".xls,.xlsx" />
              <el-option label="word" value=".doc,.docx" />
              <el-option label="pdf" value=".pdf" />
              <el-option label="txt" value=".txt" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="activeData.fileSize !== undefined" :label="$t('File size')">
            <el-input v-model.number="activeData.fileSize" :placeholder="$t('Please enter file size')">
              <el-select slot="append" v-model="activeData.sizeUnit" :style="{ width: '66px' }">
                <el-option label="KB" value="KB" />
                <el-option label="MB" value="MB" />
                <el-option label="GB" value="GB" />
              </el-select>
            </el-input>
          </el-form-item>
          <el-form-item v-if="activeData.action !== undefined" :label="$t('Upload address')">
            <el-input v-model="activeData.action" :placeholder="$t('Please enter the upload address')" clearable />
          </el-form-item>
          <el-form-item v-if="activeData['list-type'] !== undefined" :label="$t('List type')">
            <el-radio-group v-model="activeData['list-type']" size="small">
              <el-radio-button label="text">
                text
              </el-radio-button>
              <el-radio-button label="picture">
                picture
              </el-radio-button>
              <el-radio-button label="picture-card">
                picture-card
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item
            v-if="activeData.buttonText !== undefined"
            v-show="'picture-card' !== activeData['list-type']"
            :label="$t('Button text')"
          >
            <el-input v-model="activeData.buttonText" :placeholder="$t('Please enter button text')" />
          </el-form-item>
          <el-form-item v-if="activeData['range-separator'] !== undefined" :label="$t('delimiter')">
            <el-input v-model="activeData['range-separator']" :placeholder="$t('Please enter the delimiter')" />
          </el-form-item>
          <el-form-item v-if="activeData['picker-options'] !== undefined" :label="$t('time period')">
            <el-input
              v-model="activeData['picker-options'].selectableRange"
              :placeholder="$t('Please enter the time period')"
            />
          </el-form-item>
          <el-form-item v-if="activeData.format !== undefined" :label="$t('Time format')">
            <el-input
              :value="activeData.format"
              :placeholder="$t('Please enter the time format')"
              @input="setTimeValue($event)"
            />
          </el-form-item>
          <template v-if="['el-checkbox-group', 'el-radio-group', 'el-select'].indexOf(activeData.tag) > -1">
            <el-divider>{{ $t('Options') }}</el-divider>
            <draggable
              :list="activeData.options"
              :animation="340"
              group="selectItem"
              handle=".option-drag"
            >
              <div v-for="(item, index) in activeData.options" :key="index" class="select-item">
                <div class="select-line-icon option-drag">
                  <i class="el-icon-s-operation" />
                </div>
                <el-input v-model="item.label" :placeholder="$t('option name')" size="small" />
                <el-input
                  :placeholder="$t('option value')"
                  size="small"
                  :value="item.value"
                  @input="setOptionValue(item, $event)"
                />
                <div class="close-btn select-line-icon" @click="activeData.options.splice(index, 1)">
                  <i class="el-icon-remove-outline" />
                </div>
              </div>
            </draggable>
            <div style="margin-left: 20px;">
              <el-button
                style="padding-bottom: 0"
                icon="el-icon-circle-plus-outline"
                type="text"
                @click="addSelectItem"
              >
                {{ $t('Add options') }}
              </el-button>
            </div>
            <el-divider />
          </template>

          <template v-if="['el-cascader'].indexOf(activeData.tag) > -1">
            <el-divider>{{ $t('Options') }}</el-divider>
            <el-form-item :label="$t('Data type')">
              <el-radio-group v-model="activeData.dataType" size="small">
                <el-radio-button label="dynamic">
                  {{ $t('Dynamic data') }}
                </el-radio-button>
                <el-radio-button label="static">
                  {{ $t('Static data') }}
                </el-radio-button>
              </el-radio-group>
            </el-form-item>

            <template v-if="activeData.dataType === 'dynamic'">
              <el-form-item :label="$t('Tag key name')">
                <el-input v-model="activeData.labelKey" :placeholder="$t('Please enter the tag key name')" />
              </el-form-item>
              <el-form-item :label="$t('Value key name')">
                <el-input v-model="activeData.valueKey" :placeholder="$t('Please enter the value key name')" />
              </el-form-item>
              <el-form-item :label="$t('Child key name')">
                <el-input v-model="activeData.childrenKey" :placeholder="$t('Please enter the child key name')" />
              </el-form-item>
            </template>

            <el-tree
              v-if="activeData.dataType === 'static'"
              draggable
              :data="activeData.options"
              node-key="id"
              :expand-on-click-node="false"
              :render-content="renderContent"
            />
            <div v-if="activeData.dataType === 'static'" style="margin-left: 20px">
              <el-button
                style="padding-bottom: 0"
                icon="el-icon-circle-plus-outline"
                type="text"
                @click="addTreeItem"
              >
                {{ $t('Add parent') }}
              </el-button>
            </div>
            <el-divider />
          </template>

          <el-form-item v-if="activeData.optionType !== undefined" :label="$t('Option style')">
            <el-radio-group v-model="activeData.optionType">
              <el-radio-button label="default">
                {{ $t('Default') }}
              </el-radio-button>
              <el-radio-button label="button">
                {{ $t('Button') }}
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData['active-color'] !== undefined" :label="$t('Turn on color')">
            <el-color-picker v-model="activeData['active-color']" />
          </el-form-item>
          <el-form-item v-if="activeData['inactive-color'] !== undefined" :label="$t('Turn off color')">
            <el-color-picker v-model="activeData['inactive-color']" />
          </el-form-item>

          <el-form-item v-if="activeData['allow-half'] !== undefined" :label="$t('Allow half selection')">
            <el-switch v-model="activeData['allow-half']" />
          </el-form-item>
          <el-form-item v-if="activeData['show-text'] !== undefined" :label="$t('Auxiliary text')">
            <el-switch v-model="activeData['show-text']" @change="rateTextChange" />
          </el-form-item>
          <el-form-item v-if="activeData['show-score'] !== undefined" :label="$t('Show score')">
            <el-switch v-model="activeData['show-score']" @change="rateScoreChange" />
          </el-form-item>
          <el-form-item v-if="activeData['show-stops'] !== undefined" :label="$t('Show discontinuities')">
            <el-switch v-model="activeData['show-stops']" />
          </el-form-item>
          <el-form-item v-if="activeData.range !== undefined" :label="$t('Range selection')">
            <el-switch v-model="activeData.range" @change="rangeChange" />
          </el-form-item>
          <el-form-item
            v-if="activeData.border !== undefined && activeData.optionType === 'default'"
            :label="$t('Whether to have a border')"
          >
            <el-switch v-model="activeData.border" />
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-color-picker'" :label="$t('Color format')">
            <el-select
              v-model="activeData['color-format']"
              :placeholder="$t('Please select color format')"
              :style="{ width: '100%' }"
              @change="colorFormatChange"
            >
              <el-option
                v-for="(item, index) in colorFormatOptions"
                :key="index"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item
            v-if="activeData.size !== undefined &&
              (activeData.optionType === 'button' ||
                activeData.border ||
                activeData.tag === 'el-color-picker')"
            :label="$t('Option size')"
          >
            <el-radio-group v-model="activeData.size">
              <el-radio-button label="medium">
                {{ $t('Medium') }}
              </el-radio-button>
              <el-radio-button label="small">
                {{ $t('smaller') }}
              </el-radio-button>
              <el-radio-button label="mini">
                {{ $t('Mini') }}
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="activeData['show-word-limit'] !== undefined" :label="$t('Enter statistics')">
            <el-switch v-model="activeData['show-word-limit']" />
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-input-number'" :label="$t('Strict number of steps')">
            <el-switch v-model="activeData['step-strictly']" />
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-cascader'" :label="$t('Whether to multiple-select')">
            <el-switch v-model="activeData.props.props.multiple" />
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-cascader'" :label="$t('Show full path')">
            <el-switch v-model="activeData['show-all-levels']" />
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-cascader'" :label="$t('Whether to filter')">
            <el-switch v-model="activeData.filterable" />
          </el-form-item>
          <el-form-item v-if="activeData.clearable !== undefined" :label="$t('Can it be cleared?')">
            <el-switch v-model="activeData.clearable" />
          </el-form-item>
          <el-form-item v-if="activeData.showTip !== undefined" :label="$t('Show prompt')">
            <el-switch v-model="activeData.showTip" />
          </el-form-item>
          <el-form-item v-if="activeData.multiple !== undefined" :label="$t('Multiple selection of files')">
            <el-switch v-model="activeData.multiple" />
          </el-form-item>
          <el-form-item v-if="activeData['auto-upload'] !== undefined" :label="$t('Automatic upload')">
            <el-switch v-model="activeData['auto-upload']" />
          </el-form-item>
          <el-form-item v-if="activeData.readonly !== undefined" :label="$t('Whether to read only')">
            <el-switch v-model="activeData.readonly" />
          </el-form-item>
          <el-form-item v-if="activeData.disabled !== undefined" :label="$t('Whether to disable')">
            <el-switch v-model="activeData.disabled" />
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-select'" :label="$t('Is it searchable?')">
            <el-switch v-model="activeData.filterable" />
          </el-form-item>
          <el-form-item v-if="activeData.tag === 'el-select'" :label="$t('Whether to multiple-select')">
            <el-switch v-model="activeData.multiple" @change="multipleChange" />
          </el-form-item>
          <el-form-item v-if="activeData.required !== undefined" :label="$t('Is it required?')">
            <el-switch v-model="activeData.required" />
          </el-form-item>

          <template v-if="activeData.layoutTree">
            <el-divider>{{ $t('Layout structure tree') }}</el-divider>
            <el-tree
              :data="[activeData]"
              :props="layoutTreeProps"
              node-key="renderKey"
              default-expand-all
              draggable
            >
              <span slot-scope="{ node, data }">
                <span class="node-label">
                  <svg-icon class="node-icon" :icon-class="data.tagIcon" />
                  {{ node.label }}
                </span>
              </span>
            </el-tree>
          </template>

          <template v-if="activeData.layout === 'colFormItem' && activeData.tag !== 'el-button'">
            <el-divider>{{ $t('Regularity check') }}</el-divider>
            <div
              v-for="(item, index) in activeData.regList"
              :key="index"
              class="reg-item"
            >
              <span class="close-btn" @click="activeData.regList.splice(index, 1)">
                <i class="el-icon-close" />
              </span>
              <el-form-item :label="$t('Expression')">
                <el-input v-model="item.pattern" :placeholder="$t('Please enter the regular expression')" />
              </el-form-item>
              <el-form-item :label="$t('Error message')" style="margin-bottom:0">
                <el-input v-model="item.message" :placeholder="$t('Please enter an error message')" />
              </el-form-item>
            </div>
            <div style="margin-left: 20px">
              <el-button icon="el-icon-circle-plus-outline" type="text" @click="addReg">
                {{ $t('Add rules') }}
              </el-button>
            </div>
          </template>
        </el-form>
        <!-- Form properties -->
        <el-form v-show="currentTab === 'form'" size="small" label-width="90px">
          <el-form-item :label="$t('Form name')">
            <el-input v-model="formConf.formRef" :placeholder="$t('Please enter the form name（ref）')" />
          </el-form-item>
          <el-form-item :label="$t('Form model')">
            <el-input v-model="formConf.formModel" :placeholder="$t('Please enter the data model')" />
          </el-form-item>
          <el-form-item :label="$t('Verification model')">
            <el-input v-model="formConf.formRules" :placeholder="$t('Please enter the verification model')" />
          </el-form-item>
          <el-form-item :label="$t('Form size')">
            <el-radio-group v-model="formConf.size">
              <el-radio-button label="medium">
                {{ $t('Medium') }}
              </el-radio-button>
              <el-radio-button label="small">
                {{ $t('smaller') }}
              </el-radio-button>
              <el-radio-button label="mini">
                {{ $t('Mini') }}
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item :label="$t('Label alignment')">
            <el-radio-group v-model="formConf.labelPosition">
              <el-radio-button label="left">
                {{ $t('left aligned') }}
              </el-radio-button>
              <el-radio-button label="right">
                {{ $t('right aligned') }}
              </el-radio-button>
              <el-radio-button label="top">
                {{ $t('Top alignment') }}
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item :label="$t('Label width')">
            <el-input-number v-model="formConf.labelWidth" :placeholder="$t('Label width')" />
          </el-form-item>
          <el-form-item :label="$t('Grid interval')">
            <el-input-number v-model="formConf.gutter" :min="0" :placeholder="$t('Grid interval')" />
          </el-form-item>
          <el-form-item :label="$t('Disable form')">
            <el-switch v-model="formConf.disabled" />
          </el-form-item>
          <el-form-item :label="$t('Form button')">
            <el-switch v-model="formConf.formBtns" />
          </el-form-item>
          <el-form-item :label="$t('Show unselected component borders')">
            <el-switch v-model="formConf.unFocusedComponentBorder" />
          </el-form-item>
        </el-form>
      </el-scrollbar>
    </div>

    <treeNode-dialog :visible.sync="dialogVisible" :title="$t('Add options')" @commit="addNode" />
    <icons-dialog :visible.sync="iconsVisible" :current="activeData[currentIconModel]" @select="setIcon" />
  </div>
</template>

<script>
import { t } from '@/locales'

import { isArray } from 'util'
import draggable from 'vuedraggable'
import TreeNodeDialog from './TreeNodeDialog'
import { isNumberStr } from '@/utils/index'
import IconsDialog from './IconsDialog'
import {
  inputComponents,
  selectComponents,
  layoutComponents
} from '@/utils/generator/config'

const dateTimeFormat = {
  date: 'yyyy-MM-dd',
  week: 'yyyy Question WW Week',
  month: 'yyyy-MM',
  year: 'yyyy',
  datetime: 'yyyy-MM-dd HH:mm:ss',
  daterange: 'yyyy-MM-dd',
  monthrange: 'yyyy-MM',
  datetimerange: 'yyyy-MM-dd HH:mm:ss'
}

export default {
  components: {
    draggable,
    TreeNodeDialog,
    IconsDialog
  },
  props: ['showField', 'activeData', 'formConf'],
  data() {
    return {
      currentTab: 'field',
      currentNode: null,
      dialogVisible: false,
      iconsVisible: false,
      currentIconModel: null,
      dateTypeOptions: [
        {
          label: 'Sun(date)',
          value: 'date'
        },
        {
          label: 'Week(week)',
          value: 'week'
        },
        {
          label: 'month(month)',
          value: 'month'
        },
        {
          label: 'year(year)',
          value: 'year'
        },
        {
          label: 'Date time(datetime)',
          value: 'datetime'
        }
      ],
      dateRangeTypeOptions: [
        {
          label: 'Date range(daterange)',
          value: 'daterange'
        },
        {
          label: 'Monthly range(monthrange)',
          value: 'monthrange'
        },
        {
          label: 'Date time range(datetimerange)',
          value: 'datetimerange'
        }
      ],
      colorFormatOptions: [
        {
          label: 'hex',
          value: 'hex'
        },
        {
          label: 'rgb',
          value: 'rgb'
        },
        {
          label: 'rgba',
          value: 'rgba'
        },
        {
          label: 'hsv',
          value: 'hsv'
        },
        {
          label: 'hsl',
          value: 'hsl'
        }
      ],
      justifyOptions: [
        {
          label: 'start',
          value: 'start'
        },
        {
          label: 'end',
          value: 'end'
        },
        {
          label: 'center',
          value: 'center'
        },
        {
          label: 'space-around',
          value: 'space-around'
        },
        {
          label: 'space-between',
          value: 'space-between'
        }
      ],
      layoutTreeProps: {
        label(data, node) {
          return data.componentName || `${data.label}: ${data.vModel}`
        }
      }
    }
  },
  computed: {
    documentLink() {
      return (
        this.activeData.document
        || 'https://element.eleme.cn/#/en-US/component/installation'
      )
    },
    dateOptions() {
      if (
        this.activeData.type !== undefined
        && this.activeData.tag === 'el-date-picker'
      ) {
        if (this.activeData['start-placeholder'] === undefined) {
          return this.dateTypeOptions
        }
        return this.dateRangeTypeOptions
      }
      return []
    },
    tagList() {
      return [
        {
          label: t('Input component'),
          options: inputComponents
        },
        {
          label: t('Selective components'),
          options: selectComponents
        }
      ]
    }
  },
  methods: {
    addReg() {
      this.activeData.regList.push({
        pattern: '',
        message: ''
      })
    },
    addSelectItem() {
      this.activeData.options.push({
        label: '',
        value: ''
      })
    },
    addTreeItem() {
      ++this.idGlobal
      this.dialogVisible = true
      this.currentNode = this.activeData.options
    },
    renderContent(h, { node, data, store }) {
      return (
        <div class="custom-tree-node">
          <span>{node.label}</span>
          <span class="node-operation">
            <i on-click={() => this.append(data)}
              class="el-icon-plus"
              title="Add"
            ></i>
            <i on-click={() => this.remove(node, data)}
              class="el-icon-delete"
              title="Delete"
            ></i>
          </span>
        </div>
      )
    },
    append(data) {
      if (!data.children) {
        this.$set(data, 'children', [])
      }
      this.dialogVisible = true
      this.currentNode = data.children
    },
    remove(node, data) {
      const { parent } = node
      const children = parent.data.children || parent.data
      const index = children.findIndex(d => d.id === data.id)
      children.splice(index, 1)
    },
    addNode(data) {
      this.currentNode.push(data)
    },
    setOptionValue(item, val) {
      item.value = isNumberStr(val) ? +val : val
    },
    setDefaultValue(val) {
      if (Array.isArray(val)) {
        return val.join(',')
      }
      if (['string', 'number'].indexOf(val) > -1) {
        return val
      }
      if (typeof val === 'boolean') {
        return `${val}`
      }
      return val
    },
    onDefaultValueInput(str) {
      if (isArray(this.activeData.defaultValue)) {
        // Array
        this.$set(
          this.activeData,
          'defaultValue',
          str.split(',').map(val => (isNumberStr(val) ? +val : val))
        )
      } else if (['true', 'false'].indexOf(str) > -1) {
        // Boolean
        this.$set(this.activeData, 'defaultValue', JSON.parse(str))
      } else {
        // Strings and numbers
        this.$set(
          this.activeData,
          'defaultValue',
          isNumberStr(str) ? +str : str
        )
      }
    },
    onSwitchValueInput(val, name) {
      if (['true', 'false'].indexOf(val) > -1) {
        this.$set(this.activeData, name, JSON.parse(val))
      } else {
        this.$set(this.activeData, name, isNumberStr(val) ? +val : val)
      }
    },
    setTimeValue(val, type) {
      const valueFormat = type === 'week' ? dateTimeFormat.date : val
      this.$set(this.activeData, 'defaultValue', null)
      this.$set(this.activeData, 'value-format', valueFormat)
      this.$set(this.activeData, 'format', val)
    },
    spanChange(val) {
      this.formConf.span = val
    },
    multipleChange(val) {
      this.$set(this.activeData, 'defaultValue', val ? [] : '')
    },
    dateTypeChange(val) {
      this.setTimeValue(dateTimeFormat[val], val)
    },
    rangeChange(val) {
      this.$set(
        this.activeData,
        'defaultValue',
        val ? [this.activeData.min, this.activeData.max] : this.activeData.min
      )
    },
    rateTextChange(val) {
      if (val) this.activeData['show-score'] = false
    },
    rateScoreChange(val) {
      if (val) this.activeData['show-text'] = false
    },
    colorFormatChange(val) {
      this.activeData.defaultValue = null
      this.activeData['show-alpha'] = val.indexOf('a') > -1
      this.activeData.renderKey = +new Date() // Update renderKey,Re-render the component
    },
    openIconsDialog(model) {
      this.iconsVisible = true
      this.currentIconModel = model
    },
    setIcon(val) {
      this.activeData[this.currentIconModel] = val
    },
    tagChange(tagIcon) {
      let target = inputComponents.find(item => item.tagIcon === tagIcon)
      if (!target) target = selectComponents.find(item => item.tagIcon === tagIcon)
      this.$emit('tag-change', target)
    }
  }
}
</script>

<style lang="scss" scoped>
.right-board {
  width: 350px;
  position: absolute;
  right: 0;
  top: 0;
  padding-top: 3px;
  .field-box {
    position: relative;
    height: calc(100vh - 42px);
    box-sizing: border-box;
    overflow: hidden;
  }
  .el-scrollbar {
    height: 100%;
  }
}
.select-item {
  display: flex;
  border: 1px dashed #fff;
  box-sizing: border-box;
  & .close-btn {
    cursor: pointer;
    color: #f56c6c;
  }
  & .el-input + .el-input {
    margin-left: 4px;
  }
}
.select-item + .select-item {
  margin-top: 4px;
}
.select-item.sortable-chosen {
  border: 1px dashed #409eff;
}
.select-line-icon {
  line-height: 32px;
  font-size: 22px;
  padding: 0 4px;
  color: #777;
}
.option-drag {
  cursor: move;
}
.time-range {
  .el-date-editor {
    width: 227px;
  }
  ::v-deep .el-icon-time {
    display: none;
  }
}
.document-link {
  position: absolute;
  display: block;
  width: 26px;
  height: 26px;
  top: 0;
  left: 0;
  cursor: pointer;
  background: #409eff;
  z-index: 1;
  border-radius: 0 0 6px 0;
  text-align: center;
  line-height: 26px;
  color: #fff;
  font-size: 18px;
}
.node-label{
  font-size: 14px;
}
.node-icon{
  color: #bebfc3;
}
</style>
