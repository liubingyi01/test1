/* Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/*
 * String controller
 */

angular.module('flowableModeler').controller('FlowableStringPropertyCtrl', [ '$scope', function ($scope) {
	$scope.shapeId = $scope.selectedShape.id;
	$scope.valueFlushed = false;
    /** Handler called when input field is blurred */
    $scope.inputBlurred = function() {
    	$scope.valueFlushed = true;
    	if ($scope.property.value) {
    		$scope.property.value = $scope.property.value.replace(/(<([^>]+)>)/ig,"");
    	}
        $scope.updatePropertyInModel($scope.property);
    };

    $scope.enterPressed = function(keyEvent) {
        // if enter is pressed
        if (keyEvent && keyEvent.which === 13) {
            keyEvent.preventDefault();
            $scope.inputBlurred(); // we want to do the same as if the user would blur the input field
        }
        // else; do nothing
    };
    
    $scope.$on('$destroy', function controllerDestroyed() {
    	if(!$scope.valueFlushed) {
    		if ($scope.property.value) {
        		$scope.property.value = $scope.property.value.replace(/(<([^>]+)>)/ig,"");
        	}
    		$scope.updatePropertyInModel($scope.property, $scope.shapeId);
    	}
    });

}]);

/*
 * Boolean controller
 */

angular.module('flowableModeler').controller('FlowableBooleanPropertyCtrl', ['$scope', function ($scope) {

    $scope.changeValue = function() {
        if ($scope.property.key === 'oryx-defaultflow' && $scope.property.value) {
            var selectedShape = $scope.selectedShape;
            if (selectedShape) {
                var incomingNodes = selectedShape.getIncomingShapes();
                if (incomingNodes && incomingNodes.length > 0) {
                    // get first node, since there can be only one for a sequence flow
                    var rootNode = incomingNodes[0];
                    var flows = rootNode.getOutgoingShapes();
                    if (flows && flows.length > 1) {
                        // in case there are more flows, check if another flow is already defined as default
                        for (var i = 0; i < flows.length; i++) {
                            if (flows[i].resourceId != selectedShape.resourceId) {
                                var defaultFlowProp = flows[i].properties.get('oryx-defaultflow');
                                if (defaultFlowProp) {
                                    flows[i].setProperty('oryx-defaultflow', false, true);
                                }
                            }
                        }
                    }
                }
            }
        }
        $scope.updatePropertyInModel($scope.property);
    };

}]);

/*
 * Text controller
 */

angular.module('flowableModeler').controller('FlowableTextPropertyCtrl', [ '$scope', '$modal', '$timeout', function($scope, $modal, $timeout) {
    var opts = {
        template:  'editor-app/configuration/properties/text-popup.html?version=' + Date.now(),
        scope: $scope,
        prefixEvent: 'textModalEvent'
    };
    
     $scope.$on('textModalEvent.hide.before', function() {
        $timeout(function() {
            $scope.property.mode = 'read';
        }, 0);
    });
    // Open the dialog
    _internalCreateModal(opts, $modal, $scope);
}]);

angular.module('flowableModeler').controller('FlowableTextPropertyPopupCtrl', ['$scope','$http', function($scope,$http) {
	if($scope.property.title ==="配置节点人员"){
		var params = {fdStatus: "1",pageOffset: 1,pageSize: 10};
		$http({
	        method: 'POST',
	        data: params,
	        url: FLOWABLE.APP_URL.getPeopleInfo()
	    }).success(function(data, status, headers, config) {
	        $scope.peopleInfo = data.data
	        layui.use(['laypage', 'layer','table'], function(){
	          var table = layui.table;
	          var laypage = layui.laypage
	          ,layer = layui.layer;
	          laypage.render({
			    elem: 'demo7'
			    ,count: $scope.peopleInfo.count
			    ,layout: ['count', 'prev', 'page', 'next']
			    ,jump: function(obj){
			      var params = {fdStatus: "1",pageOffset: obj.curr,pageSize: 10};
			      $http({
			          method: 'POST',
			          data: params,
			          url: FLOWABLE.APP_URL.getPeopleInfo()
			      }).success(function(data, status, headers, config) {
			    	  table.render({
			              elem: '#choosePeople-table'
			              ,height: '440'
			              ,cols: [[
			                  	 {type:'checkbox'},
			                       {type: 'numbers', title: '序号',width:80,align:"center"},
			                       {field:'userName', title: '用户名称', align: 'left'},
			                       {field:'loginName', title: '登录名', align: 'left'},
			                       {field:'deptName', title: '所属部门', align: 'left'}
			                  ]]
			            	,data:data.data.items
			              ,page: false
			              ,limit:10
			            });
			      })
			    }
			  });
	        });
	    	
	    })
	    .error(function(data, status, headers, config) {

	    });
	}else if($scope.property.title ==="配置节点角色"){
		var params = {fdStatus: "1",pageOffset: 1,pageSize: 10};
		$http({
	        method: 'POST',
	        data: params,
	        url: FLOWABLE.APP_URL.getGroupsInfo()
	    }).success(function(data, status, headers, config) {
	        $scope.peopleInfo = data.data
	        layui.use(['laypage', 'layer','table'], function(){
	          var table = layui.table;
	          var laypage = layui.laypage
	          ,layer = layui.layer;
	          laypage.render({
			    elem: 'demo7'
			    ,skin: 'line'
			    ,count: $scope.peopleInfo.count
			    ,layout: ['count', 'prev', 'page', 'next']
			    ,jump: function(obj){
			      var params = {fdStatus: "1",pageOffset: obj.curr,pageSize: 10};
			      $http({
			          method: 'POST',
			          data: params,
			          url: FLOWABLE.APP_URL.getGroupsInfo()
			      }).success(function(data, status, headers, config) {
			    	  table.render({
			              elem: '#choosePeople-table'
			              ,height: '440'
			              ,cols: [[
			                  	 {type:'checkbox'},
			                       {type: 'numbers', title: '序号',width:80,align:"center"},
			                       {field:'roleName', title: '角色名称', align: 'left'},
			                       {field:'roleCode', title: '角色编码', align: 'left'},
			                       {field:'roleId', title: 'ID', align: 'left'}
			                  ]]
			            	,data:data.data.items
			              ,page: false
			              ,limit:10
			            });
			      })
			    }
			  });
	        });
	    	
	    })
	    .error(function(data, status, headers, config) {

	    });
	}
	
	
    $scope.save = function() {
    	if($scope.property.title ==="配置节点人员"){
    		var table = layui.table;
            var checkData = table.checkStatus('choosePeople-table').data;
//            if(checkData.length == 0){
////                $bw.bwUtil.msg('请选择您要操作的记录')
//                return
//            }else{
            	console.log(checkData)
//            	checkData = checkData.concat(Array.from($scope.property.value))
            	var user = checkData.map(function(item){
            		return {name:item.userName,id:item.userId}
            	})
            	var userName= checkData.map(function(item){
            		return item.userName
            	})
            	$scope.property.value = user
            	$scope.property.userName = userName.toString()
                $scope.updatePropertyInModel($scope.property);
                $scope.close();
//            }
    	}else if($scope.property.title ==="配置节点角色"){
    		var table = layui.table;
            var checkData = table.checkStatus('choosePeople-table').data;
//            if(checkData.length == 0){
////                $bw.bwUtil.msg('请选择您要操作的记录')
//                return
//            }else{
            	console.log(checkData)
            	var user = checkData.map(function(item){
            		return {name:item.roleName,id:item.roleId}
            	})
            	var userName= checkData.map(function(item){
            		return item.roleName
            	})
            	$scope.property.value = user
            	$scope.property.userName = userName.toString()
                $scope.updatePropertyInModel($scope.property);
                $scope.close();
//            }
    	}else{
    		var table = layui.table;
            var checkData = table.checkStatus('choosePeople-table').data;
            if(checkData.length == 0){
//                $bw.bwUtil.msg('请选择您要操作的记录')
                return
            }else{
                $scope.property.value = checkData[0].userName
                $scope.property.userName = userName.toString()
                $scope.updatePropertyInModel($scope.property);
                $scope.close();
            }
    	}
    	  
        
    };
    
    $scope.close = function() {
        $scope.property.mode = 'read';
        $scope.$hide();
    };
}]);